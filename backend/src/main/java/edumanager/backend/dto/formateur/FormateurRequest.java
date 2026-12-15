package edumanager.backend.dto.formateur;

import edumanager.backend.model.StatutProfil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Ajout (BF-21) ou modification (BF-22) d'un formateur.
 * motDePasse : mot de passe provisoire du compte, obligatoire uniquement à la création.
 */
public record FormateurRequest(

        @NotBlank(message = "Le nom est obligatoire.")
        @Size(max = 80, message = "Le nom est trop long.")
        String nom,

        @NotBlank(message = "Le prénom est obligatoire.")
        @Size(max = 80, message = "Le prénom est trop long.")
        String prenom,

        @NotBlank(message = "L'e-mail est obligatoire.")
        @Email(message = "L'e-mail n'est pas valide.")
        @Size(max = 254)
        String email,

        @NotBlank(message = "La spécialité est obligatoire.")
        @Size(max = 100, message = "La spécialité est trop longue.")
        String specialite,

        @NotNull(message = "Le statut est obligatoire.")
        StatutProfil statut,

        @Size(min = 8, max = 128, message = "Le mot de passe doit contenir entre 8 et 128 caractères.")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
                 message = "Le mot de passe doit contenir au moins une lettre et un chiffre.")
        String motDePasse) {
}
