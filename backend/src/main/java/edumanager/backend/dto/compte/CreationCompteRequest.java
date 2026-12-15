package edumanager.backend.dto.compte;

import edumanager.backend.model.Niveau;
import edumanager.backend.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Création d'un compte par l'administrateur (BF-07).
 * Pour un étudiant ou un formateur, le profil est créé en même temps que le compte.
 * Les champs propres à un rôle (niveau, spécialité) sont vérifiés par le service.
 */
public record CreationCompteRequest(

        @NotNull(message = "Le rôle est obligatoire.")
        Role role,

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
        String specialite,

        @NotBlank(message = "Le mot de passe initial est obligatoire.")
        @Size(min = 8, max = 128, message = "Le mot de passe doit contenir entre 8 et 128 caractères.")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
                 message = "Le mot de passe doit contenir au moins une lettre et un chiffre.")
        String motDePasse) {
}
