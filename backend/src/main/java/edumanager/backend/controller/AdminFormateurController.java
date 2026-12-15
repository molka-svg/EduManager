package edumanager.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import edumanager.backend.dto.PageReponse;
import edumanager.backend.dto.formateur.FormateurFiche;
import edumanager.backend.dto.formateur.FormateurRequest;
import edumanager.backend.dto.formateur.FormateurResume;
import edumanager.backend.dto.formateur.FormateursStats;
import edumanager.backend.model.StatutProfil;
import edumanager.backend.service.FormateurService;
import jakarta.validation.Valid;

/**
 * Gestion des formateurs (BF-20 à BF-25), réservée à l'administrateur (RG-08).
 *  GET    /api/admin/formateurs          liste (recherche, specialite, statut, page, taille)
 *  GET    /api/admin/formateurs/stats    compteurs + spécialités existantes
 *  GET    /api/admin/formateurs/{id}     fiche + formations dont il est responsable
 *  POST   /api/admin/formateurs          ajout (profil + compte)
 *  PUT    /api/admin/formateurs/{id}     modification
 *  DELETE /api/admin/formateurs/{id}     suppression (refusée s'il est responsable de formations)
 */
@RestController
@RequestMapping("/api/admin/formateurs")
@PreAuthorize("hasRole('ADMIN')")
public class AdminFormateurController {

    private final FormateurService service;

    public AdminFormateurController(FormateurService service) {
        this.service = service;
    }

    @GetMapping
    public PageReponse<FormateurResume> lister(@RequestParam(required = false) String recherche,
                                               @RequestParam(required = false) String specialite,
                                              @RequestParam(required = false) StatutProfil statut,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int taille) {
        return service.lister(recherche, specialite, statut, page, taille);
    }

    @GetMapping("/stats")
    public FormateursStats stats() {
        return service.stats();
    }

    @GetMapping("/{id}")
    public FormateurFiche consulter(@PathVariable String id) {
        return service.consulter(id);
    }

    @PostMapping
    public ResponseEntity<FormateurResume> creer(@Valid @RequestBody FormateurRequest requete) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(requete));
    }

    @PutMapping("/{id}")
    public FormateurResume modifier(@PathVariable String id, @Valid @RequestBody FormateurRequest requete) {
        return service.modifier(id, requete);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable String id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
