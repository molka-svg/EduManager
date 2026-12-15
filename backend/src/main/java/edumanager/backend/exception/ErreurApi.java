package edumanager.backend.exception;

import java.time.Instant;
import java.util.Map;

/** Format unique de toutes les réponses d'erreur de l'API. */
public record ErreurApi(int statut, String message, Map<String, String> erreurs, Instant horodatage) {

    public static ErreurApi de(int statut, String message) {
        return new ErreurApi(statut, message, Map.of(), Instant.now());
    }
}
