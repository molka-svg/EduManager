
package edumanager.backend.controller;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edumanager.backend.dto.espaceformateur.FormationFormateur;
import edumanager.backend.service.EspaceFormateurService;

@RestController
@RequestMapping("/api/formateur")
public class EspaceFormateurController {

    private final EspaceFormateurService service;

    public EspaceFormateurController(
            EspaceFormateurService service) {
        this.service = service;
    }

    @GetMapping("/formations")
    public List<FormationFormateur> mesFormations(
            @AuthenticationPrincipal Jwt jwt) {

        return service.mesFormations(jwt.getSubject());
    }
}
