package edumanager.backend.repository;

import java.util.Optional;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

import edumanager.backend.model.Role;
import edumanager.backend.model.Utilisateur;

public interface UtilisateurRepository extends MongoRepository<Utilisateur, String> {

    Optional<Utilisateur> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByRole(Role role);

    long countByRoleAndActif(Role role, boolean actif);

    long countByActif(boolean actif);

    /** Le compte de connexion relié à un profil étudiant ou formateur. */
    Optional<Utilisateur> findByProfilId(ObjectId profilId);
}
