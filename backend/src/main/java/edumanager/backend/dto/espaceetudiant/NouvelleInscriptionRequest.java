package edumanager.backend.dto.espaceetudiant;

import jakarta.validation.constraints.NotBlank;

/** Inscription de l'étudiant connecté : il choisit seulement la formation (son identité vient du jeton). */
public record NouvelleInscriptionRequest(
        @NotBlank(message = "Choisissez une formation.")
        String formationId) {
}
