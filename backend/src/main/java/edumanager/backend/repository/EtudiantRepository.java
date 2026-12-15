package edumanager.backend.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import edumanager.backend.model.Etudiant;

public interface EtudiantRepository extends MongoRepository<Etudiant, String> {

    boolean existsByEmail(String email);
}
