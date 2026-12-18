package edumanager.backend.dto.formation;

import java.time.Instant;
import java.util.List;

import edumanager.backend.model.Formation;
import edumanager.backend.model.Niveau;
import edumanager.backend.model.StatutInscription;
import edumanager.backend.model.StatutProfil;

/** Fiche détaillée d'une formation (BF-34), avec ses inscrits (BF-46) et sa moyenne (BF-53). */
public record FormationFiche(
        FormationResume formation,
        String description,
        List<Formation.Etape> etapes,
        Responsable formateur,
        Double moyenne,           // moyenne des inscrits notés
        long nbNotes,             // inscrits ayant au moins une note
        List<Inscrit> inscrits) {

    public record Responsable(String id, String prenom, String nom, String email, String specialite,
                              StatutProfil statut) {
    }

    public record Inscrit(String inscriptionId, String etudiantId, String prenom, String nom, String email,
                          Niveau niveau, StatutInscription statut, Instant dateInscription, Double moyenne) {
    }
}
