package edumanager.backend.service;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.limit;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.lookup;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.match;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.newAggregation;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.skip;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.sort;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.unwind;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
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

import com.mongodb.client.result.UpdateResult;

import edumanager.backend.dto.PageReponse;
import edumanager.backend.dto.inscription.FormationOption;
import edumanager.backend.dto.inscription.InscriptionLigne;
import edumanager.backend.dto.inscription.InscriptionsStats;
import edumanager.backend.exception.ApiException;
import edumanager.backend.model.Etudiant;
import edumanager.backend.model.Formation;
import edumanager.backend.model.Inscription;
import edumanager.backend.model.Niveau;
import edumanager.backend.model.StatutFormation;
import edumanager.backend.model.StatutInscription;
import edumanager.backend.model.StatutProfil;

/**
 * Gestion des inscriptions par l'administrateur (BF-40 à BF-46).
 *
 * Le nombre de places est contrôlé de façon ATOMIQUE (RG-04) : la place est réservée par un seul
 * updateOne qui vérifie "nbInscrits < capaciteMax" et incrémente nbInscrits en même temps.
 * Deux inscriptions simultanées ne peuvent donc pas prendre la même dernière place.
 */
@Service
public class InscriptionService {

    private static final int TAILLE_MAX = 100;

    private final MongoTemplate mongo;

    public InscriptionService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    // =================================================================
    // Liste et recherche (BF-44, BF-45, BF-46)
    // =================================================================

    /**
     * Pipeline exécuté (exemple avec un filtre de formation) :
     *   db.inscriptions.aggregate([
     *     { $match:  { formationId: ObjectId("..."), statut: "ACTIVE" } },
     *     { $sort:   { dateInscription: -1 } }, { $skip: 0 }, { $limit: 10 },
     *     { $lookup: { from: "etudiants",  localField: "etudiantId",  foreignField: "_id", as: "etudiant" } },
     *     { $lookup: { from: "formations", localField: "formationId", foreignField: "_id", as: "formation" } },
     *     { $unwind: "$etudiant" }, { $unwind: "$formation" } ])
     * Le $lookup est fait APRÈS la pagination : seulement 10 jointures, quel que soit le volume.
     */
    public PageReponse<InscriptionLigne> lister(String recherche, String formationId, String etudiantId,
                                                StatutInscription statut, int page, int taille) {
        int pageSure = Math.max(page, 0);
        int tailleSure = Math.min(Math.max(taille, 1), TAILLE_MAX);

        List<Criteria> conditions = new ArrayList<>();
        if (statut != null) conditions.add(Criteria.where("statut").is(statut));
        if (!Textes.estVide(formationId)) conditions.add(Criteria.where("formationId").is(objectId(formationId)));
        if (!Textes.estVide(etudiantId)) conditions.add(Criteria.where("etudiantId").is(objectId(etudiantId)));
        if (!Textes.estVide(recherche)) {
            // BF-45 : on cherche d'abord les étudiants correspondants, puis leurs inscriptions
            conditions.add(Criteria.where("etudiantId").in(etudiantsCorrespondants(recherche)));
        }
        Criteria filtre = conditions.isEmpty() ? new Criteria() : new Criteria().andOperator(conditions.toArray(Criteria[]::new));

        long total = mongo.count(new Query(filtre), Inscription.class);

        List<Document> lignes = mongo.aggregate(newAggregation(
                match(filtre),
                sort(Sort.by(Sort.Direction.DESC, "dateInscription").and(Sort.by("_id"))),
                skip((long) pageSure * tailleSure),
                limit(tailleSure),
                lookup("etudiants", "etudiantId", "_id", "etudiant"),
                lookup("formations", "formationId", "_id", "formation"),
                unwind("etudiant", true),
                unwind("formation", true)),
                "inscriptions", Document.class).getMappedResults();

        return PageReponse.de(lignes.stream().map(this::versLigne).toList(), pageSure, tailleSure, total);
    }

    public InscriptionsStats stats() {
        long actives = mongo.count(new Query(Criteria.where("statut").is(StatutInscription.ACTIVE)), Inscription.class);
        long annulees = mongo.count(new Query(Criteria.where("statut").is(StatutInscription.ANNULEE)), Inscription.class);
        long completes = mongo.count(new Query(Criteria.where("statut").is(StatutFormation.COMPLETE)), Formation.class);
        // Places restantes dans les formations qui acceptent encore des inscriptions
        long places = formationsOptions().stream()
                .filter(FormationOption::ouverteAuxInscriptions)
                .mapToLong(FormationOption::placesRestantes).sum();
        return new InscriptionsStats(actives, annulees, completes, places);
    }

    /** Les formations, pour les listes de choix : db.formations.find({}, { titre: 1, ... }).sort({ titre: 1 }) */
    public List<FormationOption> formationsOptions() {
        Query q = new Query().with(Sort.by("titre"));
        q.fields().include("titre", "categorie", "dateDebut", "statut", "nbInscrits", "capaciteMax");
        Instant maintenant = Instant.now();
        return mongo.find(q, Formation.class).stream().map(f -> {
            int places = Math.max(f.getCapaciteMax() - f.getNbInscrits(), 0);
            boolean ouverte = f.getStatut() != StatutFormation.ARCHIVEE && places > 0
                    && f.getDateDebut() != null && f.getDateDebut().isAfter(maintenant);
            return new FormationOption(f.getId(), f.getTitre(), f.getCategorie(), f.getDateDebut(), f.getStatut(),
                    f.getNbInscrits(), f.getCapaciteMax(), places, ouverte);
        }).toList();
    }

    // =================================================================
    // Inscrire (BF-40, BF-41, BF-42)
    // =================================================================

    public InscriptionLigne inscrire(String etudiantId, String formationId) {
        Etudiant etudiant = mongo.findById(objectId(etudiantId), Etudiant.class);
        if (etudiant == null) throw new ApiException(HttpStatus.NOT_FOUND, "Cet étudiant n'existe pas.");
        if (etudiant.getStatut() != StatutProfil.ACTIF) {
            throw new ApiException(HttpStatus.CONFLICT, "Cet étudiant est inactif : réactivez-le avant de l'inscrire.");
        }
        Formation formation = trouverFormation(formationId);
        if (formation.getStatut() == StatutFormation.ARCHIVEE) {
            throw new ApiException(HttpStatus.CONFLICT, "Cette formation est archivée : elle n'accepte plus d'inscriptions.");
        }
        if (!formation.getDateDebut().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.CONFLICT, "Cette formation a déjà commencé : les inscriptions sont closes.");
        }

        // BF-41 : une seule inscription par couple (étudiant, formation)
        Query couple = new Query(Criteria.where("etudiantId").is(objectId(etudiantId))
                .and("formationId").is(objectId(formationId)));
        Inscription existante = mongo.findOne(couple, Inscription.class);
        if (existante != null && existante.getStatut() == StatutInscription.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "Cet étudiant est déjà inscrit à cette formation.");
        }

        // BF-42 / RG-04 : réservation atomique d'une place
        if (!reserverPlace(formationId)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Cette formation est complète (" + formation.getCapaciteMax() + " places).");
        }

        try {
            String id;
            if (existante != null) {
                // Réinscription après une annulation : on réactive le même document
                // (l'index unique interdit d'en créer un second pour le même couple)
                UpdateResult r = mongo.updateFirst(
                        new Query(Criteria.where("_id").is(objectId(existante.getId())).and("statut").is(StatutInscription.ANNULEE)),
                        new Update().set("statut", StatutInscription.ACTIVE).set("dateInscription", Instant.now()),
                        Inscription.class);
                if (r.getModifiedCount() == 0) {
                    throw new DuplicateKeyException("réactivée entre-temps");
                }
                id = existante.getId();
            } else {
                id = mongo.insert(Inscription.builder()
                        .etudiantId(objectId(etudiantId))
                        .formationId(objectId(formationId))
                        .dateInscription(Instant.now())
                        .statut(StatutInscription.ACTIVE)
                        .moyenne(null)
                        .build()).getId();
            }
            return ligne(id);
        } catch (DuplicateKeyException e) {
            // Une autre requête a inscrit le même étudiant au même moment : on rend la place
            libererPlace(formationId);
            throw new ApiException(HttpStatus.CONFLICT, "Cet étudiant est déjà inscrit à cette formation.");
        }
    }

    // =================================================================
    // Annuler (BF-43, RG-10)
    // =================================================================

    public InscriptionLigne annuler(String id) {
        Inscription inscription = mongo.findById(objectId(id), Inscription.class);
        if (inscription == null) throw new ApiException(HttpStatus.NOT_FOUND, "Cette inscription n'existe pas.");
        if (inscription.getStatut() == StatutInscription.ANNULEE) {
            throw new ApiException(HttpStatus.CONFLICT, "Cette inscription est déjà annulée.");
        }
        Formation formation = trouverFormation(inscription.getFormationId().toHexString());
        if (!formation.getDateDebut().isAfter(Instant.now())) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "La formation a déjà commencé : l'inscription ne peut plus être annulée.");
        }

        // Condition statut ACTIVE dans le filtre : deux annulations simultanées ne libèrent qu'une place
        UpdateResult r = mongo.updateFirst(
                new Query(Criteria.where("_id").is(objectId(id)).and("statut").is(StatutInscription.ACTIVE)),
                new Update().set("statut", StatutInscription.ANNULEE), Inscription.class);
        if (r.getModifiedCount() == 1) {
            libererPlace(formation.getId());
        }
        return ligne(id);
    }

    // =================================================================
    // Places (champ calculé nbInscrits)
    // =================================================================

    /**
     * db.formations.updateOne(
     *   { _id: ObjectId("..."), statut: { $ne: "ARCHIVEE" }, $expr: { $lt: ["$nbInscrits", "$capaciteMax"] } },
     *   { $inc: { nbInscrits: 1 } })
     * puis passage en COMPLETE si la dernière place vient d'être prise.
     */
    private boolean reserverPlace(String formationId) {
        ObjectId id = objectId(formationId);
        UpdateResult r = mongo.updateFirst(new BasicQuery(new Document("_id", id)
                        .append("statut", new Document("$ne", StatutFormation.ARCHIVEE.name()))
                        .append("$expr", new Document("$lt", List.of("$nbInscrits", "$capaciteMax")))),
                new Update().inc("nbInscrits", 1), Formation.class);
        if (r.getModifiedCount() == 0) return false;

        mongo.updateFirst(new BasicQuery(new Document("_id", id)
                        .append("statut", StatutFormation.OUVERTE.name())
                        .append("$expr", new Document("$gte", List.of("$nbInscrits", "$capaciteMax")))),
                new Update().set("statut", StatutFormation.COMPLETE), Formation.class);
        return true;
    }

    /** $inc -1, puis retour à OUVERTE si la formation était complète. */
    private void libererPlace(String formationId) {
        ObjectId id = objectId(formationId);
        mongo.updateFirst(new BasicQuery(new Document("_id", id).append("nbInscrits", new Document("$gt", 0))),
                new Update().inc("nbInscrits", -1), Formation.class);
        mongo.updateFirst(new BasicQuery(new Document("_id", id)
                        .append("statut", StatutFormation.COMPLETE.name())
                        .append("$expr", new Document("$lt", List.of("$nbInscrits", "$capaciteMax")))),
                new Update().set("statut", StatutFormation.OUVERTE), Formation.class);
    }

    // =================================================================
    // Outils
    // =================================================================

    private InscriptionLigne ligne(String id) {
        List<Document> r = mongo.aggregate(newAggregation(
                match(Criteria.where("_id").is(objectId(id))),
                lookup("etudiants", "etudiantId", "_id", "etudiant"),
                lookup("formations", "formationId", "_id", "formation"),
                unwind("etudiant", true),
                unwind("formation", true)),
                "inscriptions", Document.class).getMappedResults();
        return versLigne(r.get(0));
    }

    private InscriptionLigne versLigne(Document d) {
        Document e = d.get("etudiant", Document.class);
        Document f = d.get("formation", Document.class);
        Instant debut = f == null ? null : instant(f.getDate("dateDebut"));
        StatutInscription statut = StatutInscription.valueOf(d.getString("statut"));
        boolean annulable = statut == StatutInscription.ACTIVE && debut != null && debut.isAfter(Instant.now());
        return new InscriptionLigne(
                d.getObjectId("_id").toHexString(),
                d.getObjectId("etudiantId").toHexString(),
                e == null ? "" : e.getString("prenom"),
                e == null ? "(étudiant supprimé)" : e.getString("nom"),
                e == null ? "" : e.getString("email"),
                e == null || e.getString("niveau") == null ? null : Niveau.valueOf(e.getString("niveau")),
                d.getObjectId("formationId").toHexString(),
                f == null ? "(formation supprimée)" : f.getString("titre"),
                f == null ? "" : f.getString("categorie"),
                debut,
                instant(d.getDate("dateInscription")),
                statut,
                d.get("moyenne") instanceof Number n ? n.doubleValue() : null,
                annulable);
    }

    /** _id des étudiants dont le nom, le prénom ou l'e-mail contient le texte (insensible à la casse). */
    private List<ObjectId> etudiantsCorrespondants(String recherche) {
        Pattern motif = Textes.motifRecherche(recherche);
        Query q = new Query(new Criteria().orOperator(
                Criteria.where("nom").regex(motif),
                Criteria.where("prenom").regex(motif),
                Criteria.where("email").regex(motif)));
        q.fields().include("_id");
        return mongo.find(q, Etudiant.class).stream().map(e -> new ObjectId(e.getId())).toList();
    }

    private Formation trouverFormation(String id) {
        Formation f = mongo.findById(objectId(id), Formation.class);
        if (f == null) throw new ApiException(HttpStatus.NOT_FOUND, "Cette formation n'existe pas.");
        return f;
    }

    private static ObjectId objectId(String id) {
        if (id == null || !ObjectId.isValid(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Identifiant inconnu.");
        }
        return new ObjectId(id);
    }

    private static Instant instant(Date date) {
        return date == null ? null : date.toInstant();
    }
}
