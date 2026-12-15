package edumanager.backend.model;

import java.time.Instant;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Compte de connexion (collection "utilisateurs").
 * Les données métier (nom, prénom...) sont dans le profil référencé par profilId.
 */
@Document(collection = "utilisateurs")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Utilisateur {

    @Id
    private String id;

    private String email;

    /** Hachage BCrypt, jamais le mot de passe en clair. */
    private String motDePasse;

    private Role role;

    /** Référence vers etudiants ou formateurs selon le rôle ; null pour un administrateur. */
    private ObjectId profilId;

    private String googleId;

    private boolean actif;

    private Instant dateCreation;
}
