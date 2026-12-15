package edumanager.backend.dto.formateur;

import edumanager.backend.model.StatutProfil;

/** Une ligne de la liste des formateurs (BF-20). */
public record FormateurResume(
        String id,
        String nom,
        String prenom,
        String email,
        String specialite,
        StatutProfil statut,
        long nbFormations,       // formations dont il est responsable
        boolean aUnCompte) {
}
