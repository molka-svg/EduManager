package edumanager.backend.dto.espaceetudiant;

import java.util.List;

/** Tableau de bord personnel de l'étudiant (BF-66) : formations suivies et moyenne. */
public record TableauDeBordEtudiant(
        int formationsAVenir,
        int formationsEnCours,
        int formationsTerminees,
        int formationsValidees,
        Double moyenneGenerale,
        List<MonInscription> prochaines,     // les 3 prochaines formations
        List<MonInscription> enCours) {      // les formations en cours
}
