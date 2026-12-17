package edumanager.backend.dto.espaceformateur;

import java.util.List;

public record NotesEtudiant(
        String inscriptionId,
        String etudiantId,
        String nom,
        String prenom,
        List<NoteEtape> notes,
        Double moyenne
) {
    public record NoteEtape(
            String code,
            String libelle,
            Integer coefficient,
            Double valeur
    ) {}
}