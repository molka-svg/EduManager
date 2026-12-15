package edumanager.backend.dto.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Données du formulaire "Modifier mon mot de passe" (BF-08). */
public record ChangementMotDePasseRequest(

        @NotBlank(message = "Le mot de passe actuel est obligatoire.")
        String motDePasseActuel,

        @NotBlank(message = "Le nouveau mot de passe est obligatoire.")
        @Size(min = 8, max = 128, message = "Le mot de passe doit contenir entre 8 et 128 caractères.")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
                 message = "Le mot de passe doit contenir au moins une lettre et un chiffre.")
        String nouveauMotDePasse) {
}
