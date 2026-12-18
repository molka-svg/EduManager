package edumanager.backend.service;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.group;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.lookup;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.match;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.newAggregation;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.sort;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.unwind;

import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.BasicQuery;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.mongodb.client.result.UpdateResult;

import edumanager.backend.dto.PageReponse;
import edumanager.backend.dto.formation.FormateurOption;
import edumanager.backend.dto.formation.FormationFiche;
import edumanager.backend.dto.formation.FormationRequest;
import edumanager.backend.dto.formation.FormationResume;
import edumanager.backend.dto.formation.FormationsStats;
import edumanager.backend.exception.ApiException;
import edumanager.backend.model.Formateur;
import edumanager.backend.model.Formation;
import edumanager.backend.model.Inscription;
import edumanager.backend.model.Niveau;
import edumanager.backend.model.StatutFormation;
import edumanager.backend.model.StatutInscription;
import edumanager.backend.model.StatutProfil;

/**
 * Gestion des formations par l'administrateur (BF-30 à BF-37, BF-53, BF-55, RG-09).
 *
 * Règles appliquées :
 *  - le statut OUVERTE / COMPLETE est calculé à partir des places, jamais saisi ;
 *  - la capacité ne peut pas descendre sous le nombre d'inscrits (contrôle ATOMIQUE dans le updateOne) ;
 *  - une étape déjà notée ne peut pas être supprimée, et les moyennes sont recalculées si les
 *    coefficients changent ;
 *  - une formation qui a des inscriptions n'est jamais supprimée : elle est archivée (RG-09).
 */
@Service
public class FormationService {

    private static final int TAILLE_MAX = 100;

    /** Tris autorisés (BF-37) : valeur du paramètre "tri" -> ordre MongoDB. */
    private static final Map<String, Sort> TRIS = Map.of(
            "date", Sort.by(Sort.Direction.ASC, "dateDebut"),
            "date-desc", Sort.by(Sort.Direction.DESC, "dateDebut"),
            "titre", Sort.by(Sort.Direction.ASC, "titre"),
            "prix", Sort.by(Sort.Direction.ASC, "prix"),
            "prix-desc", Sort.by(Sort.Direction.DESC, "prix"),
            "inscrits", Sort.by(Sort.Direction.DESC, "nbInscrits"));

    private final MongoTemplate mongo;

    public FormationService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    // =================================================================
    // Liste, recherche, filtres et tri (BF-30, BF-35, BF-36, BF-37)
    // =================================================================

    /**
     * Exemple de requête produite (recherche "java", catégorie, prix entre 300 et 900, tri par prix) :
     *   db.formations.find({ categorie: "Développement", prix: { $gte: 300, $lte: 900 },
     *                        $or: [ { titre: /java/i }, { description: /java/i }, { categorie: /java/i } ] })
     *                .sort({ prix: 1, _id: 1 }).skip(0).limit(10)
     * L'index { categorie: 1, prix: 1 } sert ce filtre ; { formateurId: 1 } sert le filtre par formateur.
     */
    public PageReponse<FormationResume> lister(String recherche, String categorie, StatutFormation statut,
                                               String formateurId, Double prixMin, Double prixMax,
                                               LocalDate debutDu, LocalDate debutAu, String tri,
                                               int page, int taille) {
        int pageSure = Math.max(page, 0);
        int tailleSure = Math.min(Math.max(taille, 1), TAILLE_MAX);

        Query requete = new Query();
        if (!Textes.estVide(categorie)) requete.addCriteria(Criteria.where("categorie").is(categorie));
        if (statut != null) requete.addCriteria(Criteria.where("statut").is(statut));
        if (!Textes.estVide(formateurId)) requete.addCriteria(Criteria.where("formateurId").is(objectId(formateurId)));
        if (prixMin != null || prixMax != null) {
            Criteria prix = Criteria.where("prix");
            if (prixMin != null) prix = prix.gte(prixMin);
            if (prixMax != null) prix = prix.lte(prixMax);
            requete.addCriteria(prix);
        }
        if (debutDu != null || debutAu != null) {
            Criteria debut = Criteria.where("dateDebut");
            if (debutDu != null) debut = debut.gte(debutJour(debutDu));
            if (debutAu != null) debut = debut.lt(debutJour(debutAu.plusDays(1)));
            requete.addCriteria(debut);
        }
        if (!Textes.estVide(recherche)) {
            Pattern motif = Textes.motifRecherche(recherche);
            requete.addCriteria(new Criteria().orOperator(
                    Criteria.where("titre").regex(motif),
                    Criteria.where("description").regex(motif),
                    Criteria.where("categorie").regex(motif)));
        }

        long total = mongo.count(requete, Formation.class);
        Sort ordre = TRIS.getOrDefault(tri == null ? "" : tri, TRIS.get("date-desc")).and(Sort.by("_id"));
        requete.with(ordre).skip((long) pageSure * tailleSure).limit(tailleSure);
        List<Formation> trouvees = mongo.find(requete, Formation.class);

        Map<String, String> noms = nomsFormateurs(trouvees);
        Map<String, Long> totaux = inscriptionsPar(trouvees.stream().map(Formation::getId).toList());
        List<FormationResume> contenu = trouvees.stream()
                .map(f -> versResume(f, noms, totaux.getOrDefault(f.getId(), 0L)))
                .toList();
        return PageReponse.de(contenu, pageSure, tailleSure, total);
    }

    /** Compteurs par statut, formations à venir et catégories existantes (db.formations.distinct("categorie")). */
    public FormationsStats stats() {
        long total = mongo.count(new Query(), Formation.class);
        long ouvertes = compterStatut(StatutFormation.OUVERTE);
        long completes = compterStatut(StatutFormation.COMPLETE);
        long archivees = compterStatut(StatutFormation.ARCHIVEE);
        long aVenir = mongo.count(new Query(Criteria.where("dateDebut").gt(Instant.now())
                .and("statut").ne(StatutFormation.ARCHIVEE)), Formation.class);
        List<String> categories = mongo.findDistinct(new Query(), "categorie", Formation.class, String.class)
                .stream().sorted(Comparator.comparing(String::toLowerCase)).toList();
        return new FormationsStats(total, ouvertes, completes, archivees, aVenir, categories);
    }

    /** Formateurs ACTIFS, proposés comme responsables dans le formulaire. */
    public List<FormateurOption> formateursOptions() {
        Query q = new Query(Criteria.where("statut").is(StatutProfil.ACTIF)).with(Sort.by("nom", "prenom"));
        return mongo.find(q, Formateur.class).stream()
                .map(f -> new FormateurOption(f.getId(), f.getPrenom(), f.getNom(), f.getSpecialite()))
                .toList();
    }

    // =================================================================
    // Fiche (BF-34, BF-46, BF-53)
    // =================================================================

    /**
     * Les inscrits sont lus avec une jointure :
     *   db.inscriptions.aggregate([
     *     { $match: { formationId: ObjectId("...") } },
     *     { $lookup: { from: "etudiants", localField: "etudiantId", foreignField: "_id", as: "etudiant" } },
     *     { $unwind: { path: "$etudiant", preserveNullAndEmptyArrays: true } },
     *     { $sort: { statut: 1, "etudiant.nom": 1, "etudiant.prenom": 1 } } ])
     * L'index { formationId: 1, statut: 1 } sert le $match.
     */
    public FormationFiche consulter(String id) {
        Formation f = trouver(id);
        Formateur responsable = f.getFormateurId() == null ? null
                : mongo.findById(f.getFormateurId(), Formateur.class);

        List<Document> lignes = mongo.aggregate(newAggregation(
                match(Criteria.where("formationId").is(new ObjectId(f.getId()))),
                lookup("etudiants", "etudiantId", "_id", "etudiant"),
                unwind("etudiant", true),
                sort(Sort.by("statut", "etudiant.nom", "etudiant.prenom"))),
                "inscriptions", Document.class).getMappedResults();

        List<FormationFiche.Inscrit> inscrits = new ArrayList<>();
        double somme = 0;
        long nbNotes = 0;
        long total = 0;
        for (Document d : lignes) {
            total++;
            Document e = d.get("etudiant", Document.class);
            StatutInscription statut = StatutInscription.valueOf(d.getString("statut"));
            Double moyenne = d.get("moyenne") instanceof Number n ? n.doubleValue() : null;
            if (statut == StatutInscription.ACTIVE && moyenne != null) {
                somme += moyenne;
                nbNotes++;
            }
            inscrits.add(new FormationFiche.Inscrit(
                    d.getObjectId("_id").toHexString(),
                    d.getObjectId("etudiantId").toHexString(),
                    e == null ? "" : e.getString("prenom"),
                    e == null ? "(étudiant supprimé)" : e.getString("nom"),
                    e == null ? "" : e.getString("email"),
                    e == null || e.getString("niveau") == null ? null : Niveau.valueOf(e.getString("niveau")),
                    statut,
                    instant(d.getDate("dateInscription")),
                    moyenne));
        }

        Map<String, String> noms = new HashMap<>();
        if (responsable != null) noms.put(responsable.getId(), responsable.getPrenom() + " " + responsable.getNom());
        return new FormationFiche(
                versResume(f, noms, total),
                f.getDescription(),
                etapesTriees(f),
                responsable == null ? null : new FormationFiche.Responsable(responsable.getId(), responsable.getPrenom(),
                        responsable.getNom(), responsable.getEmail(), responsable.getSpecialite(), responsable.getStatut()),
                nbNotes == 0 ? null : arrondi2(somme / nbNotes),
                nbNotes,
                inscrits);
    }

    // =================================================================
    // Création (BF-31)
    // =================================================================

    public FormationResume creer(FormationRequest r) {
        verifierDates(r);
        if (!r.dateDebut().isAfter(LocalDate.now(ZoneOffset.UTC))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La date de début doit être dans le futur.");
        }
        Formateur formateur = formateurActif(r.formateurId());

        Formation formation = mongo.insert(Formation.builder()
                .titre(Textes.nettoyer(r.titre()))
                .description(r.description().trim())
                .categorie(Textes.nettoyer(r.categorie()))
                .prix(arrondi2(r.prix()))
                .duree(r.duree())
                .capaciteMax(r.capaciteMax())
                .nbInscrits(0)
                .formateurId(new ObjectId(formateur.getId()))
                .dateDebut(debutJour(r.dateDebut()))
                .dateFin(debutJour(r.dateFin()))
                .statut(StatutFormation.OUVERTE)
                .etapes(construireEtapes(r.etapes(), List.of()))
                .build());
        return versResume(formation, Map.of(formateur.getId(), formateur.getPrenom() + " " + formateur.getNom()), 0);
    }

    // =================================================================
    // Modification (BF-32, BF-55)
    // =================================================================

    public FormationResume modifier(String id, FormationRequest r) {
        Formation actuelle = trouver(id);
        verifierDates(r);

        // Le formateur doit être actif, sauf s'il ne change pas (on peut corriger le titre d'une
        // formation dont le formateur a été désactivé entre-temps)
        boolean memeFormateur = actuelle.getFormateurId() != null
                && actuelle.getFormateurId().toHexString().equals(r.formateurId());
        if (!memeFormateur) formateurActif(r.formateurId());

        if (r.capaciteMax() < actuelle.getNbInscrits()) {
            throw capaciteTropPetite(actuelle.getNbInscrits());
        }

        List<Formation.Etape> etapes = construireEtapes(r.etapes(), actuelle.getEtapes());
        verifierEtapesSupprimees(actuelle, etapes);

        // Mise à jour ATOMIQUE : refusée si des inscriptions arrivées entre-temps dépassent la nouvelle capacité
        //   db.formations.updateOne({ _id: ..., nbInscrits: { $lte: capaciteMax } }, { $set: { ... } })
        UpdateResult resultat = mongo.updateFirst(
                new Query(Criteria.where("_id").is(new ObjectId(id)).and("nbInscrits").lte(r.capaciteMax())),
                new Update()
                        .set("titre", Textes.nettoyer(r.titre()))
                        .set("description", r.description().trim())
                        .set("categorie", Textes.nettoyer(r.categorie()))
                        .set("prix", arrondi2(r.prix()))
                        .set("duree", r.duree())
                        .set("capaciteMax", r.capaciteMax())
                        .set("formateurId", new ObjectId(r.formateurId()))
                        .set("dateDebut", debutJour(r.dateDebut()))
                        .set("dateFin", debutJour(r.dateFin()))
                        .set("etapes", etapes),
                Formation.class);
        if (resultat.getMatchedCount() == 0) {
            throw capaciteTropPetite(trouver(id).getNbInscrits());
        }
        ajusterStatut(id);

        if (!memesEtapes(actuelle.getEtapes(), etapes)) {
            recalculerMoyennes(id, etapes);
        }

        Formation modifiee = trouver(id);
        return versResume(modifiee, nomsFormateurs(List.of(modifiee)),
                inscriptionsPar(List.of(id)).getOrDefault(id, 0L));
    }

    // =================================================================
    // Suppression contrôlée et archivage (BF-33, RG-09)
    // =================================================================

    /** Suppression définitive, seulement si la formation n'a jamais eu d'inscription. */
    public void supprimer(String id) {
        Formation f = trouver(id);
        long nb = mongo.count(new Query(Criteria.where("formationId").is(new ObjectId(id))), Inscription.class);
        if (nb > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Cette formation a " + nb + " inscription"
                    + (nb > 1 ? "s" : "") + " : elle ne peut pas être supprimée. "
                    + "Archivez-la pour la retirer du catalogue en gardant l'historique et les notes.");
        }
        mongo.remove(f);
    }

    /** Archivage : la formation disparaît du catalogue et n'accepte plus d'inscriptions ; l'historique est conservé. */
    public FormationResume archiver(String id) {
        trouver(id);
        mongo.updateFirst(new Query(Criteria.where("_id").is(new ObjectId(id))),
                new Update().set("statut", StatutFormation.ARCHIVEE), Formation.class);
        return resume(id);
    }

    /** Retour au catalogue : le statut redevient OUVERTE ou COMPLETE selon les places. */
    public FormationResume desarchiver(String id) {
        trouver(id);
        mongo.updateFirst(new Query(Criteria.where("_id").is(new ObjectId(id)).and("statut").is(StatutFormation.ARCHIVEE)),
                new Update().set("statut", StatutFormation.OUVERTE), Formation.class);
        ajusterStatut(id);
        return resume(id);
    }

    // =================================================================
    // Étapes d'évaluation
    // =================================================================

    /**
     * Construit la liste des étapes dans l'ordre reçu. Une étape existante garde son code
     * (les notes y sont rattachées) ; une nouvelle étape reçoit un code tiré de son libellé.
     */
    private List<Formation.Etape> construireEtapes(List<FormationRequest.EtapeRequest> demandees,
                                                   List<Formation.Etape> existantes) {
        Set<String> codesExistants = new HashSet<>();
        if (existantes != null) existantes.forEach(e -> codesExistants.add(e.getCode()));

        Set<String> utilises = new HashSet<>();
        Set<String> libelles = new HashSet<>();
        List<Formation.Etape> resultat = new ArrayList<>();
        int ordre = 1;
        for (FormationRequest.EtapeRequest e : demandees) {
            String libelle = Textes.nettoyer(e.libelle());
            if (!libelles.add(libelle.toLowerCase(Locale.ROOT))) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Deux étapes portent le même libellé : « " + libelle + " ».");
            }
            String code;
            if (!Textes.estVide(e.code())) {
                code = e.code().trim();
                if (!codesExistants.contains(code)) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "L'étape « " + libelle + " » est inconnue. Actualisez la page.");
                }
                if (!utilises.add(code)) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "L'étape « " + libelle + " » apparaît deux fois.");
                }
            } else {
                code = nouveauCode(libelle, codesExistants, utilises);
                utilises.add(code);
            }
            resultat.add(new Formation.Etape(code, libelle, e.coefficient(), ordre++));
        }
        return resultat;
    }

    /** "Travaux pratiques" -> "TRAVAUX_PRATIQUES" (unique : "_2", "_3"... si besoin). */
    private static String nouveauCode(String libelle, Set<String> existants, Set<String> utilises) {
        String base = Normalizer.normalize(libelle, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        if (base.isEmpty()) base = "ETAPE";
        if (base.length() > 20) base = base.substring(0, 20);
        String code = base;
        for (int i = 2; existants.contains(code) || utilises.contains(code); i++) code = base + "_" + i;
        return code;
    }

    /** Refuse de retirer une étape pour laquelle au moins une note a déjà été saisie. */
    private void verifierEtapesSupprimees(Formation actuelle, List<Formation.Etape> nouvelles) {
        if (actuelle.getEtapes() == null) return;
        Set<String> gardees = new HashSet<>();
        nouvelles.forEach(e -> gardees.add(e.getCode()));
        for (Formation.Etape e : actuelle.getEtapes()) {
            if (gardees.contains(e.getCode())) continue;
            //   db.inscriptions.countDocuments({ formationId: ..., "notes.etape": "EXAMEN" })
            long notees = mongo.count(new Query(Criteria.where("formationId").is(new ObjectId(actuelle.getId()))
                    .and("notes.etape").is(e.getCode())), Inscription.class);
            if (notees > 0) {
                throw new ApiException(HttpStatus.CONFLICT, "L'étape « " + e.getLibelle() + " » a déjà " + notees
                        + " note" + (notees > 1 ? "s" : "") + " : elle ne peut pas être supprimée.");
            }
        }
    }

    private static boolean memesEtapes(List<Formation.Etape> a, List<Formation.Etape> b) {
        if (a == null || a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            if (!Objects.equals(a.get(i).getCode(), b.get(i).getCode())
                    || !Objects.equals(a.get(i).getCoefficient(), b.get(i).getCoefficient())) return false;
        }
        return true;
    }

    /** Coefficients modifiés : la moyenne pondérée de chaque inscrit noté est recalculée. */
    private void recalculerMoyennes(String formationId, List<Formation.Etape> etapes) {
        Query notees = new Query(Criteria.where("formationId").is(new ObjectId(formationId))
                .and("notes.0").exists(true));
        for (Inscription i : mongo.find(notees, Inscription.class)) {
            Map<String, Double> valeurs = new HashMap<>();
            for (Inscription.Note n : i.getNotes()) {
                if (n.getValeur() != null) valeurs.put(n.getEtape(), n.getValeur());
            }
            mongo.updateFirst(new Query(Criteria.where("_id").is(new ObjectId(i.getId()))),
                    new Update().set("moyenne", moyennePonderee(etapes, valeurs)), Inscription.class);
        }
    }

    /** Σ (note × coefficient) / Σ coefficients des étapes notées, arrondie à 2 décimales ; null si rien n'est noté. */
    static Double moyennePonderee(List<Formation.Etape> etapes, Map<String, Double> notes) {
        double total = 0;
        int coefficients = 0;
        for (Formation.Etape e : etapes) {
            Double note = notes.get(e.getCode());
            if (note != null) {
                total += note * e.getCoefficient();
                coefficients += e.getCoefficient();
            }
        }
        return coefficients == 0 ? null : arrondi2(total / coefficients);
    }

    // =================================================================
    // Outils
    // =================================================================

    /** Passe en COMPLETE si toutes les places sont prises, revient à OUVERTE sinon (sans toucher aux archivées). */
    private void ajusterStatut(String id) {
        ObjectId oid = new ObjectId(id);
        mongo.updateFirst(new BasicQuery(new Document("_id", oid)
                        .append("statut", StatutFormation.OUVERTE.name())
                        .append("$expr", new Document("$gte", List.of("$nbInscrits", "$capaciteMax")))),
                new Update().set("statut", StatutFormation.COMPLETE), Formation.class);
        mongo.updateFirst(new BasicQuery(new Document("_id", oid)
                        .append("statut", StatutFormation.COMPLETE.name())
                        .append("$expr", new Document("$lt", List.of("$nbInscrits", "$capaciteMax")))),
                new Update().set("statut", StatutFormation.OUVERTE), Formation.class);
    }

    private static void verifierDates(FormationRequest r) {
        if (r.dateFin().isBefore(r.dateDebut())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La date de fin ne peut pas précéder la date de début.");
        }
    }

    private Formateur formateurActif(String id) {
        Formateur f = mongo.findById(objectId(id), Formateur.class);
        if (f == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Ce formateur n'existe pas.");
        if (f.getStatut() != StatutProfil.ACTIF) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Ce formateur est inactif : choisissez un formateur actif.");
        }
        return f;
    }

    private static ApiException capaciteTropPetite(int inscrits) {
        return new ApiException(HttpStatus.CONFLICT, "La capacité ne peut pas être inférieure au nombre d'inscrits ("
                + inscrits + ").");
    }

    private Formation trouver(String id) {
        Formation f = mongo.findById(objectId(id), Formation.class);
        if (f == null) throw new ApiException(HttpStatus.NOT_FOUND, "Cette formation n'existe pas.");
        return f;
    }

    private FormationResume resume(String id) {
        Formation f = trouver(id);
        return versResume(f, nomsFormateurs(List.of(f)), inscriptionsPar(List.of(id)).getOrDefault(id, 0L));
    }

    private long compterStatut(StatutFormation statut) {
        return mongo.count(new Query(Criteria.where("statut").is(statut)), Formation.class);
    }

    /** "Prénom Nom" des formateurs responsables, en une requête : db.formateurs.find({ _id: { $in: [...] } }) */
    private Map<String, String> nomsFormateurs(List<Formation> formations) {
        List<ObjectId> ids = formations.stream().map(Formation::getFormateurId).filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) return Map.of();
        Map<String, String> noms = new HashMap<>();
        for (Formateur f : mongo.find(new Query(Criteria.where("_id").in(ids)), Formateur.class)) {
            noms.put(f.getId(), f.getPrenom() + " " + f.getNom());
        }
        return noms;
    }

    /**
     * Nombre total d'inscriptions (actives et annulées) par formation :
     *   db.inscriptions.aggregate([ { $match: { formationId: { $in: [...] } } },
     *                               { $group: { _id: "$formationId", n: { $sum: 1 } } } ])
     */
    private Map<String, Long> inscriptionsPar(List<String> ids) {
        if (ids.isEmpty()) return Map.of();
        List<Document> groupes = mongo.aggregate(newAggregation(
                match(Criteria.where("formationId").in(ids.stream().map(ObjectId::new).toList())),
                group("formationId").count().as("n")),
                "inscriptions", Document.class).getMappedResults();
        Map<String, Long> resultat = new HashMap<>();
        for (Document g : groupes) resultat.put(g.getObjectId("_id").toHexString(), ((Number) g.get("n")).longValue());
        return resultat;
    }

    private static FormationResume versResume(Formation f, Map<String, String> nomsFormateurs, long nbInscriptions) {
        String formateurId = f.getFormateurId() == null ? null : f.getFormateurId().toHexString();
        int capacite = valeur(f.getCapaciteMax());
        int inscrits = valeur(f.getNbInscrits());
        return new FormationResume(
                f.getId(), f.getTitre(), f.getCategorie(),
                f.getPrix() == null ? 0 : f.getPrix(),
                valeur(f.getDuree()), capacite, inscrits, Math.max(capacite - inscrits, 0),
                f.getDateDebut(), f.getDateFin(), f.getStatut(),
                formateurId, formateurId == null ? null : nomsFormateurs.get(formateurId),
                f.getEtapes() == null ? 0 : f.getEtapes().size(),
                nbInscriptions,
                f.getDateDebut() != null && !f.getDateDebut().isAfter(Instant.now()));
    }

    private static List<Formation.Etape> etapesTriees(Formation f) {
        if (f.getEtapes() == null) return List.of();
        return f.getEtapes().stream().sorted(Comparator.comparing(e -> valeur(e.getOrdre()))).toList();
    }

    private static Instant debutJour(LocalDate date) {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    private static ObjectId objectId(String id) {
        if (id == null || !ObjectId.isValid(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Identifiant inconnu.");
        }
        return new ObjectId(id);
    }

    private static int valeur(Integer n) {
        return n == null ? 0 : n;
    }

    private static double arrondi2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static Instant instant(Date date) {
        return date == null ? null : date.toInstant();
    }
}
