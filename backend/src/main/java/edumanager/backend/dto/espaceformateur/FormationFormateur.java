
package edumanager.backend.dto.espaceformateur;

import java.time.Instant;
import java.util.List;

import edumanager.backend.model.Formation;
import edumanager.backend.model.StatutFormation;

public record FormationFormateur(
        String id,
        String titre,
        String description,
        String categorie,
        Double prix,
        Integer duree,
        Integer capaciteMax,
        Integer nbInscrits,
        Instant dateDebut,
        Instant dateFin,
        StatutFormation statut,
        List<Formation.Etape> etapes
) {}
