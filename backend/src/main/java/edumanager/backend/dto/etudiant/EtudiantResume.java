package edumanager.backend.dto.etudiant;

import java.time.Instant;

import edumanager.backend.model.Niveau;
import edumanager.backend.model.StatutProfil;

/** Une ligne de la liste des étudiants (BF-10). */
public record EtudiantResume(
        String id,
        String nom,
        String prenom,
        String email,
        Niveau niveau,
        StatutProfil statut,
        Instant dateCreation,
        long nbInscriptions,     // inscriptions ACTIVES
        boolean aUnCompte) {
}
