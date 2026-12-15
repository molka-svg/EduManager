package edumanager.backend.service;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.group;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.match;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.newAggregation;

import java.time.Instant;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import edumanager.backend.dto.PageReponse;
import edumanager.backend.dto.formateur.FormateurFiche;
import edumanager.backend.dto.formateur.FormateurRequest;
import edumanager.backend.dto.formateur.FormateurResume;
import edumanager.backend.dto.formateur.FormateursStats;
import edumanager.backend.dto.formateur.FormationDuFormateur;
import edumanager.backend.exception.ApiException;
import edumanager.backend.model.Formateur;
import edumanager.backend.model.Role;
import edumanager.backend.model.StatutProfil;
import edumanager.backend.model.Utilisateur;
import edumanager.backend.repository.FormateurRepository;

/** Gestion des formateurs par l'administrateur (BF-20 à BF-25). */
@Service
public class FormateurService {

    private static final int TAILLE_MAX = 100;

    private final FormateurRepository formateurs;
    private final ProfilComptes comptes;
    private final MongoTemplate mongo;

    public FormateurService(FormateurRepository formateurs, ProfilComptes comptes, MongoTemplate mongo) {
        this.formateurs = formateurs;
        this.comptes = comptes;
        this.mongo = mongo;
    }

    // =================================================================
    // Liste et recherche (BF-20, BF-24)
    // =================================================================

    /**
     *   db.formateurs.find({ statut: "ACTIF", specialite: "Développement web",
     *                        $or: [ { nom: /ben/i }, { prenom: /ben/i }, { email: /ben/i }, { specialite: /ben/i } ] })
     *                .sort({ nom: 1, prenom: 1 }).skip(0).limit(10)
     */
    public PageReponse<FormateurResume> lister(String recherche, String specialite, StatutProfil statut,
                                               int page, int taille) {
        int pageSure = Math.max(page, 0);
        int tailleSure = Math.min(Math.max(taille, 1), TAILLE_MAX);

        Query requete = new Query();
        if (statut != null) requete.addCriteria(Criteria.where("statut").is(statut));
        if (!Textes.estVide(specialite)) requete.addCriteria(Criteria.where("specialite").is(specialite));
        if (!Textes.estVide(recherche)) {
            Pattern motif = Textes.motifRecherche(recherche);
            requete.addCriteria(new Criteria().orOperator(
                    Criteria.where("nom").regex(motif),
                    Criteria.where("prenom").regex(motif),
                    Criteria.where("email").regex(motif),
                    Criteria.where("specialite").regex(motif)));
        }

        long total = mongo.count(requete, Formateur.class);
        requete.with(Sort.by("nom", "prenom")).skip((long) pageSure * tailleSure).limit(tailleSure);
        List<Formateur> trouves = mongo.find(requete, Formateur.class);

        List<String> ids = trouves.stream().map(Formateur::getId).toList();
        Map<String, Long> nbFormations = formationsPar(ids);
        List<String> avecCompte = idsAvecCompte(ids);

        List<FormateurResume> contenu = trouves.stream()
                .map(f -> versResume(f, nbFormations.getOrDefault(f.getId(), 0L), avecCompte.contains(f.getId())))
                .toList();
        return PageReponse.de(contenu, pageSure, tailleSure, total);
    }

    /** Compteurs + spécialités existantes : db.formateurs.distinct("specialite") */
    public FormateursStats stats() {
        long total = formateurs.count();
        long actifs = mongo.count(new Query(Criteria.where("statut").is(StatutProfil.ACTIF)), Formateur.class);
        // Formateurs responsables d'au moins une formation : db.formations.distinct("formateurId")
        long avecFormation = mongo.findDistinct(new Query(), "formateurId", "formations", ObjectId.class).size();
        List<String> specialites = mongo.findDistinct(new Query(), "specialite", Formateur.class, String.class)
                .stream().sorted(Comparator.comparing(String::toLowerCase)).toList();
        return new FormateursStats(total, actifs, total - actifs, Math.max(total - avecFormation, 0), specialites);
    }

    // =================================================================
    // Fiche et formations du formateur (BF-25)
    // =================================================================

    /** db.formations.find({ formateurId: ObjectId("...") }).sort({ dateDebut: -1 }) */
    public FormateurFiche consulter(String id) {
        Formateur formateur = trouver(id);

        Query requete = new Query(Criteria.where("formateurId").is(new ObjectId(id)))
                .with(Sort.by(Sort.Direction.DESC, "dateDebut"));
        List<FormationDuFormateur> formations = mongo.find(requete, Document.class, "formations").stream()
                .map(d -> new FormationDuFormateur(
                        d.getObjectId("_id").toHexString(),
                        d.getString("titre"),
                        d.getString("categorie"),
                        instant(d.getDate("dateDebut")),
                        instant(d.getDate("dateFin")),
                        d.getString("statut"),
                        entier(d.get("nbInscrits")),
                        entier(d.get("capaciteMax"))))
                .toList();

        Utilisateur compte = comptes.compteDe(id).orElse(null);
        return new FormateurFiche(
                versResume(formateur, formations.size(), compte != null),
                compte == null ? null : compte.getId(),
                compte == null ? null : compte.isActif(),
                formations);
    }

    // =================================================================
    // Ajout (BF-21) et modification (BF-22)
    // =================================================================

    public FormateurResume creer(FormateurRequest r) {
        if (Textes.estVide(r.motDePasse())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Le mot de passe provisoire est obligatoire.");
        }
        String email = Textes.normaliserEmail(r.email());
        comptes.verifierEmailLibre(email, Formateur.class, null);

        Formateur formateur = formateurs.save(Formateur.builder()
                .nom(Textes.nettoyer(r.nom()))
                .prenom(Textes.nettoyer(r.prenom()))
                .email(email)
                .specialite(Textes.nettoyer(r.specialite()))
                .statut(r.statut())
                .build());
        try {
            comptes.creerCompte(email, Role.FORMATEUR, formateur.getId(), r.statut() == StatutProfil.ACTIF, r.motDePasse());
        } catch (DuplicateKeyException e) {
            formateurs.delete(formateur);
            throw new ApiException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
        }
        return versResume(formateur, 0, true);
    }

    public FormateurResume modifier(String id, FormateurRequest r) {
        Formateur formateur = trouver(id);
        String email = Textes.normaliserEmail(r.email());
        if (!email.equals(formateur.getEmail())) {
            comptes.verifierEmailLibre(email, Formateur.class, id);
        }
        formateur.setNom(Textes.nettoyer(r.nom()));
        formateur.setPrenom(Textes.nettoyer(r.prenom()));
        formateur.setEmail(email);
        formateur.setSpecialite(Textes.nettoyer(r.specialite()));
        formateur.setStatut(r.statut());
        formateurs.save(formateur);

        comptes.synchroniser(id, email, r.statut() == StatutProfil.ACTIF);

        return versResume(formateur, formationsPar(List.of(id)).getOrDefault(id, 0L),
                comptes.compteDe(id).isPresent());
    }

    // =================================================================
    // Suppression (BF-23, RG-08)
    // =================================================================

    /** Refusée tant que le formateur est responsable d'une formation : il faut d'abord la réaffecter. */
    public void supprimer(String id) {
        Formateur formateur = trouver(id);
        long nb = mongo.count(new Query(Criteria.where("formateurId").is(new ObjectId(id))), "formations");
        if (nb > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Ce formateur est responsable de " + nb + " formation"
                    + (nb > 1 ? "s" : "") + ". Réaffectez-les à un autre formateur avant de le supprimer.");
        }
        comptes.supprimerCompte(id);
        formateurs.delete(formateur);
    }

    // =================================================================
    // Outils
    // =================================================================

    private Formateur trouver(String id) {
        if (!ObjectId.isValid(id)) throw introuvable();
        return formateurs.findById(id).orElseThrow(FormateurService::introuvable);
    }

    private static ApiException introuvable() {
        return new ApiException(HttpStatus.NOT_FOUND, "Ce formateur n'existe pas.");
    }

    /**
     * Nombre de formations par formateur (index { formateurId: 1 }) :
     *   db.formations.aggregate([ { $match: { formateurId: { $in: [...] } } },
     *                             { $group: { _id: "$formateurId", n: { $sum: 1 } } } ])
     */
    private Map<String, Long> formationsPar(List<String> ids) {
        if (ids.isEmpty()) return Map.of();
        List<ObjectId> objectIds = ids.stream().map(ObjectId::new).toList();
        List<Document> groupes = mongo.aggregate(newAggregation(
                match(Criteria.where("formateurId").in(objectIds)),
                group("formateurId").count().as("n")),
                "formations", Document.class).getMappedResults();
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

    private static FormateurResume versResume(Formateur f, long nbFormations, boolean aUnCompte) {
        return new FormateurResume(f.getId(), f.getNom(), f.getPrenom(), f.getEmail(), f.getSpecialite(),
                f.getStatut(), nbFormations, aUnCompte);
    }

    private static Instant instant(Date date) {
        return date == null ? null : date.toInstant();
    }

    private static int entier(Object valeur) {
        return valeur instanceof Number n ? n.intValue() : 0;
    }
}
