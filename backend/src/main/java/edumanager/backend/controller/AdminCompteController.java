package edumanager.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import edumanager.backend.dto.PageReponse;
import edumanager.backend.dto.compte.CompteResume;
import edumanager.backend.dto.compte.CreationCompteRequest;
import edumanager.backend.dto.compte.ModificationCompteRequest;
import edumanager.backend.dto.compte.ReinitialisationMotDePasseRequest;
import edumanager.backend.dto.compte.ResumeComptes;
import edumanager.backend.dto.compte.StatutCompteRequest;
import edumanager.backend.model.Role;
import edumanager.backend.service.CompteService;
import jakarta.validation.Valid;

/**
 * Gestion des comptes utilisateurs par l'administrateur (BF-07).
 *  GET   /api/admin/comptes                 liste paginée (recherche, role, actif, page, taille)
 *  GET   /api/admin/comptes/resume          compteurs
 *  GET   /api/admin/comptes/{id}            un compte
 *  POST  /api/admin/comptes                 créer un compte (et son profil)
 *  PUT   /api/admin/comptes/{id}            modifier
 *  PATCH /api/admin/comptes/{id}/statut     activer / désactiver
 *  PUT   /api/admin/comptes/{id}/mot-de-passe  réinitialiser le mot de passe
 *
 * Double protection : la règle /api/admin/** de SecurityConfig et @PreAuthorize ci-dessous.
 */
@RestController
@RequestMapping("/api/admin/comptes")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCompteController {

    private final CompteService compteService;

    public AdminCompteController(CompteService compteService) {
        this.compteService = compteService;
    }

    @GetMapping
    public PageReponse<CompteResume> lister(@RequestParam(required = false) String recherche,
                                            @RequestParam(required = false) Role role,
                                            @RequestParam(required = false) Boolean actif,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "10") int taille) {
        return compteService.lister(recherche, role, actif, page, taille);
    }

    @GetMapping("/resume")
    public ResumeComptes resume() {
        return compteService.resume();
    }

    @GetMapping("/{id}")
    public CompteResume consulter(@PathVariable String id) {
        return compteService.consulter(id);
    }

    @PostMapping
    public ResponseEntity<CompteResume> creer(@Valid @RequestBody CreationCompteRequest requete) {
        return ResponseEntity.status(HttpStatus.CREATED).body(compteService.creer(requete));
    }

    @PutMapping("/{id}")
    public CompteResume modifier(@PathVariable String id, @Valid @RequestBody ModificationCompteRequest requete) {
        return compteService.modifier(id, requete);
    }

    @PatchMapping("/{id}/statut")
    public CompteResume changerStatut(@PathVariable String id,
                                      @Valid @RequestBody StatutCompteRequest requete,
                                      @AuthenticationPrincipal Jwt jeton) {
        return compteService.changerStatut(id, requete.actif(), jeton.getSubject());
    }

    @PutMapping("/{id}/mot-de-passe")
    public ResponseEntity<Void> reinitialiserMotDePasse(@PathVariable String id,
                                                        @Valid @RequestBody ReinitialisationMotDePasseRequest requete) {
        compteService.reinitialiserMotDePasse(id, requete.motDePasse());
        return ResponseEntity.noContent().build();
    }
}
