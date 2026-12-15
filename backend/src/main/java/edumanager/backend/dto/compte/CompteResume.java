package edumanager.backend.dto.compte;

import java.time.Instant;

import edumanager.backend.model.Niveau;
import edumanager.backend.model.Role;

/**
 * Un compte tel qu'il est affiché dans la liste de l'administration :
 * le compte de connexion + les informations utiles de son profil.
 * Ne contient jamais le mot de passe.
 */
public record CompteResume(
        String id,
        String email,
        Role role,
        boolean actif,
        Instant dateCreation,
        String profilId,
        String prenom,
        String nom,
        Niveau niveau,          // étudiant uniquement
        String specialite,      // formateur uniquement
        boolean connexionGoogle) {
}
