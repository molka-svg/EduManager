package edumanager.backend.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;

/** Erreur métier renvoyée au client avec un code HTTP et un message lisible. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus statut;

    public ApiException(HttpStatus statut, String message) {
        super(message);
        this.statut = statut;
    }
}
