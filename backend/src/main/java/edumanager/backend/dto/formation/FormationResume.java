package edumanager.backend.dto.formation;

import java.time.Instant;

import edumanager.backend.model.StatutFormation;

/** Une ligne de la liste des formations de l'administration (BF-30, BF-36, BF-37). */
public record FormationResume(
        String id,
        String titre,
        String categorie,
        double prix,
        int duree,
        int capaciteMax,
        int nbInscrits,            // inscriptions ACTIVES
        int placesRestantes,
        Instant dateDebut,
        Instant dateFin,
        StatutFormation statut,
        String formateurId,
        String formateurNom,       // "Prénom Nom", ou null si le formateur n'existe plus
        int nbEtapes,
        long nbInscriptionsTotal,  // actives + annulées : sert au contrôle de suppression (BF-33)
        boolean commencee) {
}
