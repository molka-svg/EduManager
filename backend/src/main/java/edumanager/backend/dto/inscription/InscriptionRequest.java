package edumanager.backend.dto.inscription;

import jakarta.validation.constraints.NotBlank;

/** BF-40 : inscrire un étudiant à une formation. */
public record InscriptionRequest(
        @NotBlank(message = "Choisissez un étudiant.") String etudiantId,
        @NotBlank(message = "Choisissez une formation.") String formationId) {
}
