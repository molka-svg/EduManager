package edumanager.backend.dto.etudiant;

import java.time.Instant;

/** Une inscription vue depuis la fiche d'un étudiant, avec le titre de la formation (via $lookup). */
public record InscriptionEtudiant(
        String id,
        String formationId,
        String formationTitre,
        String categorie,
        Instant dateDebut,
        Instant dateFin,
        Instant dateInscription,
        String statut,           // ACTIVE ou ANNULEE
        Double moyenne) {
}
