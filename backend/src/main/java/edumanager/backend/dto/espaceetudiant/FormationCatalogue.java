package edumanager.backend.dto.espaceetudiant;

import java.time.Instant;

import edumanager.backend.model.StatutFormation;

/** Une formation du catalogue, vue par l'étudiant connecté (BF-30, BF-34). */
public record FormationCatalogue(
        String id,
        String titre,
        String description,
        String categorie,
        Double prix,
        Integer duree,
        int capaciteMax,
        int nbInscrits,
        int placesRestantes,
        Instant dateDebut,
        Instant dateFin,
        StatutFormation statut,
        String formateur,
        int nbEtapes,
        Disponibilite disponibilite) {

    /**
     * Ce que l'étudiant peut faire avec cette formation :
     *  INSCRIT   : il y est déjà inscrit ;
     *  OUVERTE   : inscription possible (pas commencée, places restantes, non archivée) ;
     *  COMPLETE  : plus aucune place (RG-04) ;
     *  COMMENCEE : la formation a déjà commencé, les inscriptions sont closes.
     */
    public enum Disponibilite {
        INSCRIT,
        OUVERTE,
        COMPLETE,
        COMMENCEE
    }
}
