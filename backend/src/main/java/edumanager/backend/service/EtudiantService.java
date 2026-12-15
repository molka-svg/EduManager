package edumanager.backend.service;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.group;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.lookup;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.match;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.newAggregation;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.sort;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.unwind;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.BasicQuery;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import edumanager.backend.dto.PageReponse;
import edumanager.backend.dto.etudiant.EtudiantFiche;
import edumanager.backend.dto.etudiant.EtudiantRequest;
import edumanager.backend.dto.etudiant.EtudiantResume;
import edumanager.backend.dto.etudiant.EtudiantsStats;
import edumanager.backend.dto.etudiant.InscriptionEtudiant;
import edumanager.backend.exception.ApiException;
import edumanager.backend.model.Etudiant;
import edumanager.backend.model.Niveau;
import edumanager.backend.model.Role;
import edumanager.backend.model.StatutProfil;
import edumanager.backend.model.Utilisateur;
import edumanager.backend.repository.EtudiantRepository;

/** Gestion des étudiants par l'administrateur (BF-10 à BF-16). */
@Service
public class EtudiantService {

    private static final int TAILLE_MAX = 100;

    private final EtudiantRepository etudiants;
    private final ProfilComptes comptes;
    private final MongoTemplate mongo;

    public EtudiantService(EtudiantRepository etudiants, ProfilComptes comptes, MongoTemplate mongo) {
        this.etudiants = etudiants;
        this.comptes = comptes;
        this.mongo = mongo;
    }

    // =================================================================
    // Liste, recherche, filtres (BF-10, BF-15, BF-16)
    // =================================================================

    /**
     * Exemple de requête produite :
     *   db.etudiants.find({ niveau: "M1", statut: "ACTIF",
     *                       $or: [ { nom: /lin/i }, { prenom: /lin/i }, { email: /lin/i } ] })
     *               .sort({ nom: 1, prenom: 1 }).skip(0).limit(10)
     * L'index { niveau: 1, statut: 1 } sert les filtres.
     */
    public PageReponse<EtudiantResume> lister(String recherche, Niveau niveau, StatutProfil statut,
                                              String tri, int page, int taille) {
        int pageSure = Math.max(page, 0);
        int tailleSure = Math.min(Math.max(taille, 1), TAILLE_MAX);

        Query requete = new Query();
        if (niveau != null) requete.addCriteria(Criteria.where("niveau").is(niveau));
        if (statut != null) requete.addCriteria(Criteria.where("statut").is(statut));
        if (!Textes.estVide(recherche)) {
            Pattern motif = Textes.motifRecherche(recherche);
            requete.addCriteria(new Criteria().orOperator(
                    Criteria.where("nom").regex(motif),
                    Criteria.where("prenom").regex(motif),
                    Criteria.where("email").regex(motif)));
        }

        long total = mongo.count(requete, Etudiant.class);

        Sort ordre = "recent".equals(tri)
                ? Sort.by(Sort.Direction.DESC, "dateCreation")
                : Sort.by("nom", "prenom");
        requete.with(ordre).skip((long) pageSure * tailleSure).limit(tailleSure);
        List<Etudiant> trouves = mongo.find(requete, Etudiant.class);

        Map<String, Long> inscriptions = inscriptionsActivesPar(trouves.stream().map(Etudiant::getId).toList());
        List<String> avecCompte = idsAvecCompte(trouves.stream().map(Etudiant::getId).toList());

        List<EtudiantResume> contenu = trouves.stream()
                .map(e -> versResume(e, inscriptions.getOrDefault(e.getId(), 0L), avecCompte.contains(e.getId())))
                .toList();
        return PageReponse.de(contenu, pageSure, tailleSure, total);
    }

    /**
     * Compteurs par statut et par niveau, en une agrégation :
     *   db.etudiants.aggregate([ { $group: { _id: { niveau: "$niveau", statut: "$statut" }, n: { $sum: 1 } } } ])
     */
    public EtudiantsStats stats() {
        List<Document> groupes = mongo.aggregate(
                newAggregation(group("niveau", "statut").count().as("n")),
                "etudiants", Document.class).getMappedResults();

        Map<String, Long> parNiveau = new LinkedHashMap<>();
        for (Niveau n : Niveau.values()) parNiveau.put(n.name(), 0L);
        long actifs = 0, inactifs = 0;
        for (Document g : groupes) {
            // Avec 2 champs de regroupement, Spring les place dans _id : { niveau, statut }
            Document cle = g.get("_id", Document.class);
            long n = ((Number) g.get("n")).longValue();
            parNiveau.merge(cle.getString("niveau"), n, Long::sum);
            if ("ACTIF".equals(cle.getString("statut"))) actifs += n; else inactifs += n;
        }
        return new EtudiantsStats(actifs + inactifs, actifs, inactifs, parNiveau);
    }

    // =================================================================
    // Fiche détaillée (BF-12)
    // =================================================================

    /**
     * Les inscriptions de l'étudiant avec le titre de chaque formation (jointure) :
     *   db.inscriptions.aggregate([
     *     { $match:  { etudiantId: ObjectId("...") } },
     *     { $lookup: { from: "formations", localField: "formationId", foreignField: "_id", as: "formation" } },
     *     { $unwind: "$formation" },
     *     { $sort:   { dateInscription: -1 } } ])
     */
    public EtudiantFiche consulter(String id) {
        Etudiant etudiant = trouver(id);

        List<Document> lignes = mongo.aggregate(newAggregation(
                match(Criteria.where("etudiantId").is(new ObjectId(id))),
                lookup("formations", "formationId", "_id", "formation"),
                unwind("formation"),
                sort(Sort.Direction.DESC, "dateInscription")),
                "inscriptions", Document.class).getMappedResults();

        List<InscriptionEtudiant> inscriptions = new ArrayList<>();
        double somme = 0;
        int nbMoyennes = 0;
        for (Document d : lignes) {
            Document f = d.get("formation", Document.class);
            Double moyenne = d.get("moyenne") instanceof Number n ? n.doubleValue() : null;
            String statut = d.getString("statut");
            inscriptions.add(new InscriptionEtudiant(
                    d.getObjectId("_id").toHexString(),
                    f.getObjectId("_id").toHexString(),
                    f.getString("titre"),
                    f.getString("categorie"),
                    instant(f.getDate("dateDebut")),
                    instant(f.getDate("dateFin")),
                    instant(d.getDate("dateInscription")),
                    statut,
                    moyenne));
            if (moyenne != null && "ACTIVE".equals(statut)) {
                somme += moyenne;
                nbMoyennes++;
            }
        }
        // Moyenne générale : moyenne des formations notées, arrondie à 2 décimales
        Double moyenneGenerale = nbMoyennes == 0 ? null : Math.round(somme / nbMoyennes * 100) / 100.0;
        long actives = inscriptions.stream().filter(i -> "ACTIVE".equals(i.statut())).count();

        Utilisateur compte = comptes.compteDe(id).orElse(null);
        return new EtudiantFiche(
                versResume(etudiant, actives, compte != null),
                compte == null ? null : compte.getId(),
                compte == null ? null : compte.isActif(),
                moyenneGenerale,
                inscriptions);
    }

    // =================================================================
    // Ajout (BF-11) et modification (BF-13)
    // =================================================================

    /** Crée le profil, puis son compte de connexion (mot de passe provisoire). */
    public EtudiantResume creer(EtudiantRequest r) {
        if (Textes.estVide(r.motDePasse())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Le mot de passe provisoire est obligatoire.");
        }
        String email = Textes.normaliserEmail(r.email());
        comptes.verifierEmailLibre(email, Etudiant.class, null);

        Etudiant etudiant = etudiants.save(Etudiant.builder()
                .nom(Textes.nettoyer(r.nom()))
                .prenom(Textes.nettoyer(r.prenom()))
                .email(email)
                .niveau(r.niveau())
                .statut(r.statut())
                .dateCreation(Instant.now())   // BF-11 : renseignée automatiquement
                .build());
        try {
            comptes.creerCompte(email, Role.ETUDIANT, etudiant.getId(), r.statut() == StatutProfil.ACTIF, r.motDePasse());
        } catch (DuplicateKeyException e) {
            etudiants.delete(etudiant);   // on annule le profil : pas d'étudiant sans compte
            throw new ApiException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
        }
        return versResume(etudiant, 0, true);
    }

    public EtudiantResume modifier(String id, EtudiantRequest r) {
        Etudiant etudiant = trouver(id);
        String email = Textes.normaliserEmail(r.email());
        if (!email.equals(etudiant.getEmail())) {
            comptes.verifierEmailLibre(email, Etudiant.class, id);
        }
        etudiant.setNom(Textes.nettoyer(r.nom()));
        etudiant.setPrenom(Textes.nettoyer(r.prenom()));
        etudiant.setEmail(email);
        etudiant.setNiveau(r.niveau());
        etudiant.setStatut(r.statut());
        etudiants.save(etudiant);

        // Le compte suit : même e-mail, et INACTIF = ne peut plus se connecter
        comptes.synchroniser(id, email, r.statut() == StatutProfil.ACTIF);

        return versResume(etudiant, inscriptionsActivesPar(List.of(id)).getOrDefault(id, 0L),
                comptes.compteDe(id).isPresent());
    }

    // =================================================================
    // Suppression (BF-14, RG-08)
    // =================================================================

    /**
     * Supprime l'étudiant, ses inscriptions et son compte, et libère ses places :
     *  1. db.inscriptions.distinct("formationId", { etudiantId, statut: "ACTIVE" })   (places à libérer)
     *  2. db.inscriptions.deleteMany({ etudiantId })
     *  3. db.formations.updateMany({ _id: { $in: [...] } }, { $inc: { nbInscrits: -1 } })
     *  4. db.formations.updateMany({ _id: { $in: [...] }, statut: "COMPLETE",
     *                               $expr: { $lt: ["$nbInscrits", "$capaciteMax"] } }, { $set: { statut: "OUVERTE" } })
     *  5. db.utilisateurs.deleteOne({ profilId })   puis   db.etudiants.deleteOne({ _id })
     * MongoDB tourne ici sans replica set, donc sans transaction multi-documents. L'ordre est choisi
     * pour qu'une interruption ne crée jamais de surréservation (RG-04) : au pire une place reste comptée.
     */
    public void supprimer(String id) {
        Etudiant etudiant = trouver(id);
        ObjectId etudiantId = new ObjectId(id);

        List<ObjectId> formations = mongo.findDistinct(
                new Query(Criteria.where("etudiantId").is(etudiantId).and("statut").is("ACTIVE")),
                "formationId", "inscriptions", ObjectId.class);

        mongo.remove(new Query(Criteria.where("etudiantId").is(etudiantId)), "inscriptions");
        if (!formations.isEmpty()) {
            mongo.updateMulti(new Query(Criteria.where("_id").in(formations)),
                    new Update().inc("nbInscrits", -1), "formations");
            mongo.updateMulti(new BasicQuery(new Document("_id", new Document("$in", formations))
                            .append("statut", "COMPLETE")
                            .append("$expr", new Document("$lt", List.of("$nbInscrits", "$capaciteMax")))),
                    new Update().set("statut", "OUVERTE"), "formations");
        }
        comptes.supprimerCompte(id);
        etudiants.delete(etudiant);
    }

    // =================================================================
    // Outils
    // =================================================================

    private Etudiant trouver(String id) {
        if (!ObjectId.isValid(id)) throw introuvable();
        return etudiants.findById(id).orElseThrow(EtudiantService::introuvable);
    }

    private static ApiException introuvable() {
        return new ApiException(HttpStatus.NOT_FOUND, "Cet étudiant n'existe pas.");
    }

    /**
     * Nombre d'inscriptions actives par étudiant, pour une page de résultats :
     *   db.inscriptions.aggregate([ { $match: { etudiantId: { $in: [...] }, statut: "ACTIVE" } },
     *                               { $group: { _id: "$etudiantId", n: { $sum: 1 } } } ])
     */
    private Map<String, Long> inscriptionsActivesPar(List<String> ids) {
        if (ids.isEmpty()) return Map.of();
        List<ObjectId> objectIds = ids.stream().map(ObjectId::new).toList();
        List<Document> groupes = mongo.aggregate(newAggregation(
                match(Criteria.where("etudiantId").in(objectIds).and("statut").is("ACTIVE")),
                group("etudiantId").count().as("n")),
                "inscriptions", Document.class).getMappedResults();
        Map<String, Long> resultat = new HashMap<>();
        for (Document g : groupes) {
            resultat.put(g.getObjectId("_id").toHexString(), ((Number) g.get("n")).longValue());
        }
        return resultat;
    }

    private List<String> idsAvecCompte(List<String> ids) {
        if (ids.isEmpty()) return List.of();
        Query q = new Query(Criteria.where("profilId").in(ids.stream().map(ObjectId::new).toList()));
        q.fields().include("profilId");
        return mongo.find(q, Utilisateur.class).stream().map(u -> u.getProfilId().toHexString()).toList();
    }

    private static EtudiantResume versResume(Etudiant e, long nbInscriptions, boolean aUnCompte) {
        return new EtudiantResume(e.getId(), e.getNom(), e.getPrenom(), e.getEmail(), e.getNiveau(),
                e.getStatut(), e.getDateCreation(), nbInscriptions, aUnCompte);
    }

    private static Instant instant(Date date) {
        return date == null ? null : date.toInstant();
    }
}
