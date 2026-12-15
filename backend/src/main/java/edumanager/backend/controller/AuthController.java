package edumanager.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edumanager.backend.dto.auth.ChangementMotDePasseRequest;
import edumanager.backend.dto.auth.ConnexionRequest;
import edumanager.backend.dto.auth.ConnexionResponse;
import edumanager.backend.dto.auth.UtilisateurConnecte;
import edumanager.backend.service.AuthService;
import jakarta.validation.Valid;

/**
 * Authentification.
 *  POST /api/auth/connexion     : public, renvoie un jeton JWT
 *  GET  /api/auth/moi           : utilisateur connecté (jeton obligatoire)
 *  PUT  /api/auth/mot-de-passe  : modifier son mot de passe (jeton obligatoire)
 * La déconnexion se fait côté client en supprimant le jeton (API sans état).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/connexion")
    public ConnexionResponse connexion(@Valid @RequestBody ConnexionRequest requete) {
        return authService.connecter(requete);
    }

    /** L'identité vient du jeton (claim "sub"), jamais d'un paramètre de l'URL (RG-06). */
    @GetMapping("/moi")
    public UtilisateurConnecte moi(@AuthenticationPrincipal Jwt jeton) {
        return authService.moi(jeton.getSubject());
    }

    @PutMapping("/mot-de-passe")
    public ResponseEntity<Void> changerMotDePasse(@AuthenticationPrincipal Jwt jeton,
                                                  @Valid @RequestBody ChangementMotDePasseRequest requete) {
        authService.changerMotDePasse(jeton.getSubject(), requete);
        return ResponseEntity.noContent().build();
    }
}
