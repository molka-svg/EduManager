
package edumanager.backend.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import edumanager.backend.dto.espaceformateur.EtudiantInscrit;
import edumanager.backend.dto.espaceformateur.FormationFormateur;
import edumanager.backend.dto.espaceformateur.NoteRequest;
import edumanager.backend.dto.espaceformateur.NotesEtudiant;
import edumanager.backend.exception.ApiException;
import edumanager.backend.model.Formation;
import edumanager.backend.model.Role;
import edumanager.backend.model.Utilisateur;
import edumanager.backend.repository.UtilisateurRepository;

@Service
public class EspaceFormateurService {

    private final MongoTemplate mongo;
    private final UtilisateurRepository utilisateurs;

    public EspaceFormateurService(
            MongoTemplate mongo,
            UtilisateurRepository utilisateurs) {

        this.mongo = mongo;
        this.utilisateurs = utilisateurs;
    }

    // Identification du formateur connecté

    private ObjectId formateurConnecte(String idCompte) {

        Utilisateur compte = utilisateurs.findById(idCompte)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "Veuillez vous reconnecter."));

        if (compte.getRole() != Role.FORMATEUR
                || compte.getProfilId() == null) {

            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "Cet espace est réservé aux formateurs.");
        }

        return compte.getProfilId();
    }

    // =====================================================
    // MES FORMATIONS
    // =====================================================

    public List<FormationFormateur> mesFormations(String idCompte) {

        ObjectId formateurId = formateurConnecte(idCompte);

        Query query = new Query(
                Criteria.where("formateurId").is(formateurId))
                .with(Sort.by(Sort.Direction.ASC, "dateDebut"));

        return mongo.find(query, Formation.class)
                .stream()
                .map(f -> new FormationFormateur(
                        f.getId(),
                        f.getTitre(),
                        f.getDescription(),
                        f.getCategorie(),
                        f.getPrix(),
                        f.getDuree(),
                        f.getCapaciteMax(),
                        f.getNbInscrits(),
                        f.getDateDebut(),
                        f.getDateFin(),
                        f.getStatut(),
                        f.getEtapes()
                ))
                .toList();
    }

    // =====================================================
    // ÉTUDIANTS INSCRITS
    // =====================================================

    public List<EtudiantInscrit> etudiantsInscrits(String idCompte) {

        ObjectId formateurId = formateurConnecte(idCompte);

        var pipeline = Aggregation.newAggregation(

                Aggregation.match(
                        Criteria.where("formateurId")
                                .is(formateurId)),

                Aggregation.lookup(
                        "inscriptions", "_id",
                        "formationId", "inscription"),

                Aggregation.unwind("inscription"),

                Aggregation.match(
                        Criteria.where("inscription.statut")
                                .is("ACTIVE")),

                Aggregation.lookup(
                        "etudiants", "inscription.etudiantId",
                        "_id", "etudiant"),

                Aggregation.unwind("etudiant"),

                Aggregation.sort(
                        Sort.Direction.ASC,
                        "etudiant.nom", "etudiant.prenom")
        );

        return mongo.aggregate(
                pipeline, "formations", Document.class)
                .getMappedResults()
                .stream()
                .map(f -> {

                    Document e = f.get(
                            "etudiant", Document.class);

                    Document i = f.get(
                            "inscription", Document.class);

                    return new EtudiantInscrit(
                            i.getObjectId("_id").toHexString(),
                            e.getObjectId("_id").toHexString(),
                            e.getString("nom"),
                            e.getString("prenom"),
                            e.getString("email"),
                            e.getString("niveau"),
                            f.getObjectId("_id").toHexString(),
                            f.getString("titre"),
                            i.get("moyenne") instanceof Number m
                                    ? m.doubleValue() : null
                    );
                })
                .toList();
    }

    // =====================================================
    // VÉRIFICATION DES AUTORISATIONS
    // =====================================================

    private ObjectId objectId(String id) {

        if (id == null || !ObjectId.isValid(id)) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    "Identifiant inconnu.");
        }

        return new ObjectId(id);
    }

    private Formation formationAutorisee(
            ObjectId formateurId,
            ObjectId formationId) {

        Query query = new Query(
                Criteria.where("_id").is(formationId)
                        .and("formateurId").is(formateurId));

        Formation formation = mongo.findOne(
                query, Formation.class);

        if (formation == null) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    "Formation introuvable.");
        }

        return formation;
    }

    // =====================================================
    // CONSULTATION DES NOTES
    // =====================================================

    public List<NotesEtudiant> notesFormation(
            String idCompte,
            String formationId) {

        ObjectId formateurId = formateurConnecte(idCompte);
        ObjectId id = objectId(formationId);

        Formation formation = formationAutorisee(
                formateurId, id);

        var pipeline = Aggregation.newAggregation(

                Aggregation.match(
                        Criteria.where("formationId").is(id)
                                .and("statut").is("ACTIVE")),

                Aggregation.lookup(
                        "etudiants", "etudiantId",
                        "_id", "etudiant"),

                Aggregation.unwind("etudiant"),

                Aggregation.sort(
                        Sort.Direction.ASC,
                        "etudiant.nom", "etudiant.prenom")
        );

        return mongo.aggregate(
                pipeline, "inscriptions", Document.class)
                .getMappedResults()
                .stream()
                .map(i -> {

                    Document e = i.get(
                            "etudiant", Document.class);

                    Map<String, Double> valeurs = new HashMap<>();

                    for (Document n : i.getList(
                            "notes", Document.class, List.of())) {

                        if (n.get("valeur") instanceof Number v) {
                            valeurs.put(
                                    n.getString("etape"),
                                    v.doubleValue());
                        }
                    }

                    List<NotesEtudiant.NoteEtape> notes =
                            formation.getEtapes()
                                    .stream()
                                    .map(etape ->
                                            new NotesEtudiant.NoteEtape(
                                                etape.getCode(),
                                                etape.getLibelle(),
                                                etape.getCoefficient(),
                                                valeurs.get(etape.getCode())
                                            ))
                                    .toList();

                    return new NotesEtudiant(
                            i.getObjectId("_id").toHexString(),
                            e.getObjectId("_id").toHexString(),
                            e.getString("nom"),
                            e.getString("prenom"),
                            notes,
                            i.get("moyenne") instanceof Number m
                                    ? m.doubleValue() : null
                    );
                })
                .toList();
    }

    // =====================================================
    // AJOUT ET MODIFICATION D'UNE NOTE
    // =====================================================

    public void enregistrerNote(
            String idCompte,
            String inscriptionId,
            NoteRequest request) {

        ObjectId formateurId = formateurConnecte(idCompte);

        if (request == null
                || request.etape() == null
                || request.valeur() == null
                || !Double.isFinite(request.valeur())
                || request.valeur() < 0
                || request.valeur() > 20) {

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "La note doit être comprise entre 0 et 20.");
        }

        ObjectId id = objectId(inscriptionId);

        var collection = mongo.getCollection("inscriptions");

        Document inscription = collection.find(
                new Document("_id", id)
                        .append("statut", "ACTIVE"))
                .first();

        if (inscription == null) {
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    "Inscription introuvable.");
        }

        ObjectId formationId =
                inscription.getObjectId("formationId");

        Formation formation = formationAutorisee(
                formateurId, formationId);

        boolean etapeExiste = formation.getEtapes()
                .stream()
                .anyMatch(e ->
                        e.getCode().equals(request.etape()));

        if (!etapeExiste) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Cette étape d'évaluation n'existe pas.");
        }

        List<Document> notes = new ArrayList<>(
                inscription.getList(
                        "notes", Document.class, List.of()));

        // Remplacer l'ancienne note si elle existe

        notes.removeIf(n ->
                request.etape().equals(n.getString("etape")));

        notes.add(
                new Document("etape", request.etape())
                        .append("valeur", request.valeur()));

        // Calcul de la moyenne pondérée

        Double moyenne = calculerMoyenne(formation, notes);

        // Enregistrement atomique des notes et de la moyenne

        Document filtre = new Document("_id", id)
                .append("formationId", formationId)
                .append("statut", "ACTIVE")
                .append("notes", inscription.get("notes"));

        Document modification = new Document("$set",
                new Document("notes", notes)
                        .append("moyenne", moyenne));

        var resultat = collection.updateOne(
                filtre, modification);

        if (resultat.getMatchedCount() == 0) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Les données ont changé. Actualisez la page.");
        }
    }

    // =====================================================
    // CALCUL DE LA MOYENNE PONDÉRÉE
    // =====================================================

    private Double calculerMoyenne(
            Formation formation,
            List<Document> notes) {

        Map<String, Double> valeurs = new HashMap<>();

        for (Document note : notes) {

            if (note.get("valeur") instanceof Number v) {
                valeurs.put(
                        note.getString("etape"),
                        v.doubleValue());
            }
        }

        double total = 0;
        int coefficients = 0;

        for (Formation.Etape etape : formation.getEtapes()) {

            Double note = valeurs.get(etape.getCode());

            if (note != null) {

                total += note * etape.getCoefficient();
                coefficients += etape.getCoefficient();
            }
        }

        if (coefficients == 0) {
            return null;
        }

        return Math.round(
                (total / coefficients) * 100.0) / 100.0;
    }
}
