package edumanager.backend.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edumanager.backend.dto.statistique.Statistiques;
import edumanager.backend.service.StatistiqueService;

/** GET /api/admin/statistiques : tableau de bord de l'administrateur (BF-60 à BF-65). */
@RestController
@RequestMapping("/api/admin/statistiques")
@PreAuthorize("hasRole('ADMIN')")
public class AdminStatistiqueController {

    private final StatistiqueService service;

    public AdminStatistiqueController(StatistiqueService service) {
        this.service = service;
    }

    @GetMapping
    public Statistiques statistiques() {
        return service.calculer();
    }
}
