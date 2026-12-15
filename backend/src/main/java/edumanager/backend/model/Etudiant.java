package edumanager.backend.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Profil d'un étudiant (collection "etudiants"). */
@Document(collection = "etudiants")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Etudiant {

    @Id
    private String id;

    private String nom;

    private String prenom;

    private String email;

    private Niveau niveau;

    private StatutProfil statut;

    private Instant dateCreation;
}
