package edumanager.backend.dto.formateur;

import java.time.Instant;

/** Une formation dont le formateur est responsable (BF-25). */
public record FormationDuFormateur(
        String id,
        String titre,
        String categorie,
        Instant dateDebut,
        Instant dateFin,
        String statut,
        int nbInscrits,
        int capaciteMax) {
}
