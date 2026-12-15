package edumanager.backend.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import edumanager.backend.model.Utilisateur;

public interface UtilisateurRepository extends MongoRepository<Utilisateur, String> {

    /** Requête générée par Spring : db.utilisateurs.findOne({ email: ? }) */
    Optional<Utilisateur> findByEmail(String email);
}
