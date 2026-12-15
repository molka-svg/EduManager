package edumanager.backend.dto.etudiant;

import java.util.List;

/** Fiche détaillée d'un étudiant et de ses inscriptions (BF-12). */
public record EtudiantFiche(
        EtudiantResume etudiant,
        String compteId,
        Boolean compteActif,
        Double moyenneGenerale,
        List<InscriptionEtudiant> inscriptions) {
}
