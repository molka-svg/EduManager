package edumanager.backend.dto.espaceetudiant;

import java.time.Instant;

import edumanager.backend.model.StatutInscription;

/** Une inscription de l'étudiant connecté, avec sa formation et son formateur (BF-47). */
public record MonInscription(
        String id,
        String formationId,
        String formationTitre,
        String categorie,
        String formateur,
        Instant dateDebut,
        Instant dateFin,
        Instant dateInscription,
        StatutInscription statut,
        Periode periode,
        Double moyenne,
        boolean annulable) {         // BF-43 / RG-10 : ACTIVE et formation pas encore commencée

    /** Où en est la formation par rapport à aujourd'hui. */
    public enum Periode {
        A_VENIR,
        EN_COURS,
        TERMINEE
    }
}
