
package edumanager.backend.service;

import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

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

    private ObjectId formateurConnecte(String idCompte) {

        Utilisateur compte = utilisateurs.findById(idCompte)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "Veuillez vous reconnecter."));

        if (compte.getRole() != Role.FORMATEUR
                || compte.getProfilId() == null) {

            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "Cet espace est reserve aux formateurs.");
        }

        return compte.getProfilId();
    }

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
}
