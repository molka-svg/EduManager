package edumanager.backend.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Profil d'un formateur (collection "formateurs"). */
@Document(collection = "formateurs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Formateur {

    @Id
    private String id;

    private String nom;

    private String prenom;

    private String email;

    private String specialite;

    private StatutProfil statut;
}
