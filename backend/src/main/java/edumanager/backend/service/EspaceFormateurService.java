

package edumanager.backend.service;

import java.util.List;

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
                        "inscriptions",
                        "_id",
                        "formationId",
                        "inscription"),

                Aggregation.unwind("inscription"),

                Aggregation.match(
                        Criteria.where("inscription.statut")
                                .is("ACTIVE")),

                Aggregation.lookup(
                        "etudiants",
                        "inscription.etudiantId",
                        "_id",
                        "etudiant"),

                Aggregation.unwind("etudiant"),

                Aggregation.sort(
                        Sort.Direction.ASC,
                        "etudiant.nom",
                        "etudiant.prenom")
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
}
