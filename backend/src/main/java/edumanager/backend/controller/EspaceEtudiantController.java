package edumanager.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import edumanager.backend.dto.PageReponse;
import edumanager.backend.dto.espaceetudiant.FormationCatalogue;
import edumanager.backend.dto.espaceetudiant.FormationDetail;
import edumanager.backend.dto.espaceetudiant.MesNotes;
import edumanager.backend.dto.espaceetudiant.MonInscription;
import edumanager.backend.dto.espaceetudiant.NouvelleInscriptionRequest;
import edumanager.backend.dto.espaceetudiant.TableauDeBordEtudiant;
import edumanager.backend.service.EspaceEtudiantService;
import edumanager.backend.service.ReleveService;
import jakarta.validation.Valid;

/**
 * Espace de l'étudiant connecté. L'identité vient toujours du jeton JWT, jamais de l'URL (RG-06).
 *  GET   /api/etudiant/tableau-de-bord                  tableau de bord personnel (BF-66)
 *  GET   /api/etudiant/formations                       catalogue : recherche, categorie, prixMin, prixMax,
 *                                                       aVenir, disponibles, tri, page, taille (BF-30, BF-35 à BF-37)
 *  GET   /api/etudiant/formations/categories            catégories du catalogue
 *  GET   /api/etudiant/formations/{id}                  détail d'une formation (BF-34)
 *  GET   /api/etudiant/inscriptions                     mes inscriptions (BF-47)
 *  POST  /api/etudiant/inscriptions                     m'inscrire à une formation (BF-40 à BF-42)
 *  PATCH /api/etudiant/inscriptions/{id}/annulation     annuler mon inscription (BF-43, RG-10)
 *  GET   /api/etudiant/notes                            mes notes et ma moyenne générale (BF-54)
 *  GET   /api/etudiant/notes/releve                     mon relevé de notes en PDF (BF-71)
 */
@RestController
@RequestMapping("/api/etudiant")
@PreAuthorize("hasRole('ETUDIANT')")
public class EspaceEtudiantController {

    private final EspaceEtudiantService service;
    private final ReleveService releves;

    public EspaceEtudiantController(EspaceEtudiantService service, ReleveService releves) {
        this.service = service;
        this.releves = releves;
    }

    @GetMapping("/tableau-de-bord")
    public TableauDeBordEtudiant tableauDeBord(@AuthenticationPrincipal Jwt jeton) {
        return service.tableauDeBord(jeton.getSubject());
    }

    @GetMapping("/formations")
    public PageReponse<FormationCatalogue> catalogue(@AuthenticationPrincipal Jwt jeton,
                                                     @RequestParam(required = false) String recherche,
                                                     @RequestParam(required = false) String categorie,
                                                     @RequestParam(required = false) Double prixMin,
                                                     @RequestParam(required = false) Double prixMax,
                                                     @RequestParam(defaultValue = "false") boolean aVenir,
                                                     @RequestParam(defaultValue = "false") boolean disponibles,
                                                     @RequestParam(defaultValue = "date") String tri,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "9") int taille) {
        return service.catalogue(jeton.getSubject(), recherche, categorie, prixMin, prixMax, aVenir, disponibles,
                tri, page, taille);
    }

    @GetMapping("/formations/categories")
    public List<String> categories() {
        return service.categories();
    }

    @GetMapping("/formations/{id}")
    public FormationDetail detail(@AuthenticationPrincipal Jwt jeton, @PathVariable String id) {
        return service.detail(jeton.getSubject(), id);
    }

    @GetMapping("/inscriptions")
    public List<MonInscription> mesInscriptions(@AuthenticationPrincipal Jwt jeton) {
        return service.mesInscriptions(jeton.getSubject());
    }

    @PostMapping("/inscriptions")
    public ResponseEntity<MonInscription> inscrire(@AuthenticationPrincipal Jwt jeton,
                                                   @Valid @RequestBody NouvelleInscriptionRequest requete) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.inscrire(jeton.getSubject(), requete.formationId()));
    }

    /** L'inscription n'est jamais supprimée : son statut passe à ANNULEE et la place est libérée. */
    @PatchMapping("/inscriptions/{id}/annulation")
    public MonInscription annuler(@AuthenticationPrincipal Jwt jeton, @PathVariable String id) {
        return service.annuler(jeton.getSubject(), id);
    }

    @GetMapping("/notes")
    public MesNotes mesNotes(@AuthenticationPrincipal Jwt jeton) {
        return service.mesNotes(jeton.getSubject());
    }

    @GetMapping("/notes/releve")
    public ResponseEntity<byte[]> releve(@AuthenticationPrincipal Jwt jeton) {
        ReleveService.Releve r = releves.duCompte(jeton.getSubject());
        return Telechargement.pdf(r.nomFichier(), r.contenu());
    }
}
