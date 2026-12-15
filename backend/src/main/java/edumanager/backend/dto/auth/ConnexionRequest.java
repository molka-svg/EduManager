package edumanager.backend.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Données envoyées par le formulaire de connexion. */
public record ConnexionRequest(

        @NotBlank(message = "L'e-mail est obligatoire.")
        @Email(message = "L'e-mail n'est pas valide.")
        @Size(max = 254)
        String email,

        @NotBlank(message = "Le mot de passe est obligatoire.")
        @Size(max = 128)
        String motDePasse) {
}
