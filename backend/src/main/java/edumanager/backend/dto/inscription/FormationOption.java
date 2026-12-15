package edumanager.backend.dto.inscription;

import java.time.Instant;

import edumanager.backend.model.StatutFormation;

/** Une formation proposée dans les listes de choix (inscription, filtres). */
public record FormationOption(
        String id,
        String titre,
        String categorie,
        Instant dateDebut,
        StatutFormation statut,
        int nbInscrits,
        int capaciteMax,
        int placesRestantes,
        boolean ouverteAuxInscriptions) {   // non archivée, pas commencée, places restantes
}
