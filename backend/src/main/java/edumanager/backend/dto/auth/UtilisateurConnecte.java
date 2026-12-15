package edumanager.backend.dto.auth;

import edumanager.backend.model.Role;

/**
 * Informations publiques de l'utilisateur connecté.
 * Ne contient jamais le mot de passe ni son hachage.
 */
public record UtilisateurConnecte(String id, String email, Role role, String prenom, String nom) {
}
