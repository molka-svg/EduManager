package edumanager.backend.dto.compte;

import edumanager.backend.model.Niveau;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Modification d'un compte. Le rôle ne se modifie pas : un compte étudiant
 * est lié à un profil étudiant, le changer de rôle casserait ce lien.
 */
public record ModificationCompteRequest(

        @NotBlank(message = "L'e-mail est obligatoire.")
        @Email(message = "L'e-mail n'est pas valide.")
        @Size(max = 254)
        String email,

        @Size(max = 80, message = "Le prénom est trop long.")
        String prenom,

        @Size(max = 80, message = "Le nom est trop long.")
        String nom,

        Niveau niveau,

        @Size(max = 100, message = "La spécialité est trop longue.")
        String specialite) {
}
