package edumanager.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import edumanager.backend.dto.PageReponse;
import edumanager.backend.dto.inscription.FormationOption;
import edumanager.backend.dto.inscription.InscriptionLigne;
import edumanager.backend.dto.inscription.InscriptionRequest;
import edumanager.backend.dto.inscription.InscriptionsStats;
import edumanager.backend.model.StatutInscription;
import edumanager.backend.service.ExportService;
import edumanager.backend.service.InscriptionService;
import jakarta.validation.Valid;

/**
 * Gestion des inscriptions par l'administrateur (BF-40 à BF-46).
 *  GET   /api/admin/inscriptions                 liste (recherche, formationId, etudiantId, statut, page, taille)
 *  GET   /api/admin/inscriptions/export          export CSV de la liste filtrée (BF-70)
 *  GET   /api/admin/inscriptions/stats           compteurs
 *  GET   /api/admin/inscriptions/formations      formations proposées (places restantes)
 *  POST  /api/admin/inscriptions                 inscrire un étudiant
 *  PATCH /api/admin/inscriptions/{id}/annulation annuler (avant le début de la formation)
 */
@RestController
@RequestMapping("/api/admin/inscriptions")
@PreAuthorize("hasRole('ADMIN')")
public class AdminInscriptionController {

    private final InscriptionService service;
    private final ExportService exports;

    public AdminInscriptionController(InscriptionService service, ExportService exports) {
        this.service = service;
        this.exports = exports;
    }

    @GetMapping
    public PageReponse<InscriptionLigne> lister(@RequestParam(required = false) String recherche,
                                                @RequestParam(required = false) String formationId,
                                                @RequestParam(required = false) String etudiantId,
                                                @RequestParam(required = false) StatutInscription statut,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int taille) {
        return service.lister(recherche, formationId, etudiantId, statut, page, taille);
    }

    /** Export CSV avec les mêmes filtres que la liste (BF-70). */
    @GetMapping("/export")
    public ResponseEntity<byte[]> exporter(@RequestParam(required = false) String recherche,
                                           @RequestParam(required = false) String formationId,
                                           @RequestParam(required = false) String etudiantId,
                                           @RequestParam(required = false) StatutInscription statut) {
        return Telechargement.csv("inscriptions", exports.inscriptions(recherche, formationId, etudiantId, statut));
    }

    @GetMapping("/stats")
    public InscriptionsStats stats() {
        return service.stats();
    }

    @GetMapping("/formations")
    public List<FormationOption> formations() {
        return service.formationsOptions();
    }

    @PostMapping
    public ResponseEntity<InscriptionLigne> inscrire(@Valid @RequestBody InscriptionRequest requete) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.inscrire(requete.etudiantId(), requete.formationId()));
    }

    /** Annulation : l'inscription n'est jamais supprimée, son statut passe à ANNULEE. */
    @PatchMapping("/{id}/annulation")
    public InscriptionLigne annuler(@PathVariable String id) {
        return service.annuler(id);
    }
}
