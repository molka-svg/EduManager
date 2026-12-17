
package edumanager.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import edumanager.backend.dto.espaceformateur.FormationFormateur;
import edumanager.backend.dto.espaceformateur.EtudiantInscrit;
import edumanager.backend.dto.espaceformateur.NoteRequest;
import edumanager.backend.dto.espaceformateur.NotesEtudiant;
import edumanager.backend.service.EspaceFormateurService;

@RestController
@RequestMapping("/api/formateur")
public class EspaceFormateurController {

    private final EspaceFormateurService service;

    public EspaceFormateurController(
            EspaceFormateurService service) {

        this.service = service;
    }

    // Mes formations

    @GetMapping("/formations")
    public List<FormationFormateur> mesFormations(
            @AuthenticationPrincipal Jwt jwt) {

        return service.mesFormations(jwt.getSubject());
    }

    // Étudiants inscrits

    @GetMapping("/etudiants")
    public List<EtudiantInscrit> etudiantsInscrits(
            @AuthenticationPrincipal Jwt jwt) {

        return service.etudiantsInscrits(jwt.getSubject());
    }

    // Consultation des notes d'une formation

    @GetMapping("/formations/{formationId}/notes")
    public List<NotesEtudiant> notesFormation(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String formationId) {

        return service.notesFormation(
                jwt.getSubject(), formationId);
    }

    // Ajout ou modification d'une note

    @PatchMapping("/inscriptions/{inscriptionId}/notes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void enregistrerNote(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable String inscriptionId,
            @RequestBody NoteRequest request) {

        service.enregistrerNote(
                jwt.getSubject(),
                inscriptionId,
                request);
    }
}
