package edumanager.backend.dto.auth;

import java.time.Instant;

/** Réponse à une connexion réussie : le jeton et l'utilisateur connecté. */
public record ConnexionResponse(String jeton, Instant expiration, UtilisateurConnecte utilisateur) {
}
