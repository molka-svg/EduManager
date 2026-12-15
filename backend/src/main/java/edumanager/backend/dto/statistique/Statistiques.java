package edumanager.backend.dto.statistique;

import java.util.List;

/** Tableau de bord de l'administrateur (BF-60 à BF-65). Chaque liste est le résultat d'une agrégation. */
public record Statistiques(
        Totaux totaux,                                     // BF-60
        Double prixMoyen,                                  // BF-63
        Double noteMoyenne,                                // BF-63
        double tauxRemplissage,                            // places occupées / places offertes (%)
        List<InscriptionsFormation> inscriptionsParFormation, // BF-61
        List<CategorieFormations> formationsParCategorie,  // BF-62
        List<InscriptionsFormation> top5Formations,        // BF-64
        List<MeilleurEtudiant> top5Etudiants,              // BF-65
        List<InscriptionsMois> inscriptionsParMois) {

    public record Totaux(long etudiants, long formateurs, long formations, long inscriptionsActives,
                         long inscriptionsAnnulees) {
    }

    public record InscriptionsFormation(String id, String titre, String categorie, long nbInscrits, long capaciteMax) {
    }

    public record CategorieFormations(String categorie, long nbFormations) {
    }

    public record MeilleurEtudiant(String id, String prenom, String nom, String niveau, double moyenne,
                                   long nbFormationsNotees) {
    }

    /** mois : "2026-12" */
    public record InscriptionsMois(String mois, long nbInscriptions) {
    }
}
