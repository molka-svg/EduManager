package edumanager.backend.dto.espaceetudiant;

import java.time.Instant;
import java.util.List;

/** Les notes de l'étudiant connecté et sa moyenne générale (BF-54, RG-06). */
public record MesNotes(
        Double moyenneGenerale,
        int formationsValidees,
        int formationsNonValidees,
        int formationsEnCours,
        List<FormationNotee> formations) {

    /** Une formation suivie avec la note de chaque étape. */
    public record FormationNotee(
            String inscriptionId,
            String formationId,
            String formationTitre,
            String formateur,
            Instant dateDebut,
            Instant dateFin,
            List<NoteEtape> etapes,
            int etapesNotees,
            Double moyenne,
            Resultat resultat) {
    }

    /** note = null tant que le formateur n'a pas noté cette étape. */
    public record NoteEtape(int ordre, String code, String libelle, int coefficient, Double note) {
    }

    /**
     *  VALIDEE / NON_VALIDEE : toutes les étapes sont notées, moyenne >= 10 ou < 10 ;
     *  EN_COURS : au moins une note, mais pas toutes (moyenne provisoire) ;
     *  SANS_NOTE : aucune étape notée pour l'instant.
     */
    public enum Resultat {
        VALIDEE,
        NON_VALIDEE,
        EN_COURS,
        SANS_NOTE
    }
}
