package edumanager.backend.dto.inscription;

import java.time.Instant;

import edumanager.backend.model.Niveau;
import edumanager.backend.model.StatutInscription;

/** Une inscription avec l'étudiant et la formation joints ($lookup), pour la liste de l'administration. */
public record InscriptionLigne(
        String id,
        String etudiantId,
        String etudiantPrenom,
        String etudiantNom,
        String etudiantEmail,
        Niveau etudiantNiveau,
        String formationId,
        String formationTitre,
        String formationCategorie,
        Instant formationDateDebut,
        Instant dateInscription,
        StatutInscription statut,
        Double moyenne,
        boolean annulable) {      // BF-43 : ACTIVE et formation pas encore commencée
}
