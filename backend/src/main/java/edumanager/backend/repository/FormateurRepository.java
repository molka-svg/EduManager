package edumanager.backend.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import edumanager.backend.model.Formateur;

public interface FormateurRepository extends MongoRepository<Formateur, String> {

    boolean existsByEmail(String email);
}
