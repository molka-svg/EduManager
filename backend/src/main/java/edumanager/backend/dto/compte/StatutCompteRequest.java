package edumanager.backend.dto.compte;

import jakarta.validation.constraints.NotNull;

/** Activation ou désactivation d'un compte. */
public record StatutCompteRequest(@NotNull(message = "Le statut est obligatoire.") Boolean actif) {
}
