package edumanager.backend.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import edumanager.backend.dto.formation.FormateurOption;
import edumanager.backend.dto.formation.FormationFiche;
import edumanager.backend.dto.formation.FormationRequest;
import edumanager.backend.dto.formation.FormationResume;
import edumanager.backend.dto.formation.FormationsStats;
import edumanager.backend.model.StatutFormation;
import edumanager.backend.service.FormationService;
import jakarta.validation.Valid;

/**
 * Gestion des formations (BF-30 à BF-37, BF-53, BF-55), réservée à l'administrateur (RG-08).
 *  GET    /api/admin/formations                  liste (recherche, categorie, statut, formateurId,
 *                                                prixMin, prixMax, debutDu, debutAu, tri, page, taille)
 *  GET    /api/admin/formations/stats            compteurs + catégories existantes
 *  GET    /api/admin/formations/formateurs       formateurs actifs (choix du responsable)
 *  GET    /api/admin/formations/{id}             fiche + inscrits + moyenne
 *  POST   /api/admin/formations                  création
 *  PUT    /api/admin/formations/{id}             modification (étapes comprises)
 *  PATCH  /api/admin/formations/{id}/archivage   archivage (RG-09)
 *  PATCH  /api/admin/formations/{id}/desarchivage retour au catalogue
 *  DELETE /api/admin/formations/{id}             suppression (refusée si elle a des inscriptions)
 */
@RestController
@RequestMapping("/api/admin/formations")
@PreAuthorize("hasRole('ADMIN')")
public class AdminFormationController {

    private final FormationService service;

    public AdminFormationController(FormationService service) {
        this.service = service;
    }

    @GetMapping
    public PageReponse<FormationResume> lister(
            @RequestParam(required = false) String recherche,
            @RequestParam(required = false) String categorie,
            @RequestParam(required = false) StatutFormation statut,
            @RequestParam(required = false) String formateurId,
            @RequestParam(required = false) Double prixMin,
            @RequestParam(required = false) Double prixMax,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debutDu,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debutAu,
            @RequestParam(defaultValue = "date-desc") String tri,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int taille) {
        return service.lister(recherche, categorie, statut, formateurId, prixMin, prixMax, debutDu, debutAu,
                tri, page, taille);
    }

    @GetMapping("/stats")
    public FormationsStats stats() {
        return service.stats();
    }

    @GetMapping("/formateurs")
    public List<FormateurOption> formateurs() {
        return service.formateursOptions();
    }

    @GetMapping("/{id}")
    public FormationFiche consulter(@PathVariable String id) {
        return service.consulter(id);
    }

    @PostMapping
    public ResponseEntity<FormationResume> creer(@Valid @RequestBody FormationRequest requete) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(requete));
    }

    @PutMapping("/{id}")
    public FormationResume modifier(@PathVariable String id, @Valid @RequestBody FormationRequest requete) {
        return service.modifier(id, requete);
    }

    @PatchMapping("/{id}/archivage")
    public FormationResume archiver(@PathVariable String id) {
        return service.archiver(id);
    }

    @PatchMapping("/{id}/desarchivage")
    public FormationResume desarchiver(@PathVariable String id) {
        return service.desarchiver(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable String id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
