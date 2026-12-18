package edumanager.backend.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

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

    /** Index unique violé (e-mail déjà utilisé...) : la base refuse le doublon. */
    @ExceptionHandler(DuplicateKeyException.class)
    ResponseEntity<ErreurApi> doublon(DuplicateKeyException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ErreurApi.de(409, "Cette valeur est déjà utilisée (adresse e-mail en double ?)."));
    }

    /** Paramètre d'URL du mauvais type, par exemple ?role=PIRATE ou ?page=abc. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ErreurApi> parametreInvalide(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest()
                .body(ErreurApi.de(400, "Le paramètre « " + e.getName() + " » n'est pas valide."));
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

    /** Adresse inconnue : 404 plutôt qu'une erreur 500 trompeuse. */
    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ErreurApi> adresseInconnue(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ErreurApi.de(404, "Cette adresse n'existe pas."));
    }

    /** Méthode HTTP non prévue sur cette adresse (DELETE au lieu de PATCH...). */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErreurApi> methodeNonPrevue(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(ErreurApi.de(405, "Cette action n'est pas disponible à cette adresse."));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErreurApi> inattendue(Exception e) {
        LOG.error("Erreur inattendue", e);
        return ResponseEntity.internalServerError()
                .body(ErreurApi.de(500, "Une erreur inattendue est survenue."));
    }
}
