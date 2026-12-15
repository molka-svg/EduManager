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
import edumanager.backend.dto.etudiant.EtudiantFiche;
import edumanager.backend.dto.etudiant.EtudiantRequest;
import edumanager.backend.dto.etudiant.EtudiantResume;
import edumanager.backend.dto.etudiant.EtudiantsStats;
import edumanager.backend.model.Niveau;
import edumanager.backend.model.StatutProfil;
import edumanager.backend.service.EtudiantService;
import jakarta.validation.Valid;

/**
 * Gestion des étudiants (BF-10 à BF-16), réservée à l'administrateur (RG-08).
 *  GET    /api/admin/etudiants          liste (recherche, niveau, statut, tri, page, taille)
 *  GET    /api/admin/etudiants/stats    compteurs par statut et par niveau
 *  GET    /api/admin/etudiants/{id}     fiche + inscriptions
 *  POST   /api/admin/etudiants          ajout (profil + compte)
 *  PUT    /api/admin/etudiants/{id}     modification
 *  DELETE /api/admin/etudiants/{id}     suppression (inscriptions et compte compris)
 */
@RestController
@RequestMapping("/api/admin/etudiants")
@PreAuthorize("hasRole('ADMIN')")
public class AdminEtudiantController {

    private final EtudiantService service;

    public AdminEtudiantController(EtudiantService service) {
        this.service = service;
    }

    @GetMapping
    public PageReponse<EtudiantResume> lister(@RequestParam(required = false) String recherche,
                                              @RequestParam(required = false) Niveau niveau,
                                              @RequestParam(required = false) StatutProfil statut,
                                              @RequestParam(defaultValue = "nom") String tri,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int taille) {
        return service.lister(recherche, niveau, statut, tri, page, taille);
    }

    @GetMapping("/stats")
    public EtudiantsStats stats() {
        return service.stats();
    }

    @GetMapping("/{id}")
    public EtudiantFiche consulter(@PathVariable String id) {
        return service.consulter(id);
    }

    @PostMapping
    public ResponseEntity<EtudiantResume> creer(@Valid @RequestBody EtudiantRequest requete) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(requete));
    }

    @PutMapping("/{id}")
    public EtudiantResume modifier(@PathVariable String id, @Valid @RequestBody EtudiantRequest requete) {
        return service.modifier(id, requete);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable String id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
