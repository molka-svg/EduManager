
package edumanager.backend.dto.espaceformateur;

public record EtudiantInscrit(
        String inscriptionId,
        String etudiantId,
        String nom,
        String prenom,
        String email,
        String niveau,
        String formationId,
        String formation,
        Double moyenne
) {}
