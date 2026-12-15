package edumanager.backend.dto.compte;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Nouveau mot de passe provisoire attribué par l'administrateur. */
public record ReinitialisationMotDePasseRequest(

        @NotBlank(message = "Le mot de passe est obligatoire.")
        @Size(min = 8, max = 128, message = "Le mot de passe doit contenir entre 8 et 128 caractères.")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
                 message = "Le mot de passe doit contenir au moins une lettre et un chiffre.")
        String motDePasse) {
}
