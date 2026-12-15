package edumanager.backend.dto.formateur;

import java.util.List;

/** Fiche d'un formateur et des formations dont il est responsable (BF-25). */
public record FormateurFiche(
        FormateurResume formateur,
        String compteId,
        Boolean compteActif,
        List<FormationDuFormateur> formations) {
}
