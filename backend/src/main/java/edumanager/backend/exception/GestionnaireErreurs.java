package edumanager.backend.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Transforme les exceptions en réponses JSON claires.
 * Aucun détail technique (pile d'appels, requête...) n'est jamais envoyé au client.
 */
@RestControllerAdvice
public class GestionnaireErreurs {

    private static final Logger LOG = LoggerFactory.getLogger(GestionnaireErreurs.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErreurApi> metier(ApiException e) {
        return ResponseEntity.status(e.getStatut()).body(ErreurApi.de(e.getStatut().value(), e.getMessage()));
    }

    /** Erreurs de validation (@Valid) : un message par champ. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErreurApi> validation(MethodArgumentNotValidException e) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
                .forEach(f -> erreurs.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return ResponseEntity.badRequest()
                .body(new ErreurApi(400, "Certaines informations sont invalides.", erreurs, Instant.now()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErreurApi> corpsIllisible(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(ErreurApi.de(400, "Requête mal formée."));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErreurApi> accesRefuse(AccessDeniedException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ErreurApi.de(403, "Vous n'avez pas les droits pour cette action."));
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ErreurApi> nonAuthentifie(AuthenticationException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ErreurApi.de(401, "Veuillez vous reconnecter."));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErreurApi> inattendue(Exception e) {
        LOG.error("Erreur inattendue", e);
        return ResponseEntity.internalServerError()
                .body(ErreurApi.de(500, "Une erreur inattendue est survenue."));
    }
}
