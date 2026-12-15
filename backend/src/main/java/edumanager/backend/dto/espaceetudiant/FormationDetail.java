package edumanager.backend.dto.espaceetudiant;

import java.util.List;

/**
 * Détail d'une formation pour l'étudiant (BF-34) : la formation, ses étapes d'évaluation
 * et, s'il y est inscrit, son inscription (pour pouvoir l'annuler).
 */
public record FormationDetail(
        FormationCatalogue formation,
        String formateurSpecialite,
        List<EtapeFormation> etapes,
        String inscriptionId,        // inscription ACTIVE de l'étudiant, sinon null
        boolean annulable) {         // BF-43 : inscrit et formation pas encore commencée

    public record EtapeFormation(int ordre, String code, String libelle, int coefficient) {
    }
}
