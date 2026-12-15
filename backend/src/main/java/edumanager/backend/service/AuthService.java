package edumanager.backend.service;

import java.util.Locale;

import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import edumanager.backend.dto.auth.ChangementMotDePasseRequest;
import edumanager.backend.dto.auth.ConnexionRequest;
import edumanager.backend.dto.auth.ConnexionResponse;
import edumanager.backend.dto.auth.UtilisateurConnecte;
import edumanager.backend.exception.ApiException;
import edumanager.backend.model.Role;
import edumanager.backend.model.Utilisateur;
import edumanager.backend.repository.UtilisateurRepository;
import edumanager.backend.security.JwtService;

@Service
public class AuthService {

    /** Message volontairement identique que l'e-mail existe ou non (on ne révèle pas les comptes existants). */
    private static final String IDENTIFIANTS_INCORRECTS = "E-mail ou mot de passe incorrect.";

    /** Hachage factice utilisé quand l'e-mail est inconnu, pour que le temps de réponse soit le même. */
    private static final String HACHAGE_FACTICE = "$2a$10$RBLuEBJoFhG4Dg/IJoPOm.Nm.PaG21/o2aoRnzwQTjcdkCbqE8w3S";

    private final UtilisateurRepository utilisateurs;
    private final PasswordEncoder encodeur;
    private final JwtService jwtService;
    private final MongoTemplate mongo;

    public AuthService(UtilisateurRepository utilisateurs, PasswordEncoder encodeur,
                       JwtService jwtService, MongoTemplate mongo) {
        this.utilisateurs = utilisateurs;
        this.encodeur = encodeur;
        this.jwtService = jwtService;
        this.mongo = mongo;
    }

    /** BF-01 / BF-03 : vérifie les identifiants et renvoie un jeton JWT. */
    public ConnexionResponse connecter(ConnexionRequest requete) {
        String email = normaliser(requete.email());
        Utilisateur utilisateur = utilisateurs.findByEmail(email).orElse(null);

        boolean motDePasseOk;
        if (utilisateur == null || utilisateur.getMotDePasse() == null) {
            encodeur.matches(requete.motDePasse(), HACHAGE_FACTICE);
            motDePasseOk = false;
        } else {
            motDePasseOk = encodeur.matches(requete.motDePasse(), utilisateur.getMotDePasse());
        }
        if (!motDePasseOk) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, IDENTIFIANTS_INCORRECTS);
        }
        if (!utilisateur.isActif()) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "Votre compte est désactivé. Contactez l'administration de l'école.");
        }

        JwtService.JetonGenere jeton = jwtService.generer(utilisateur);
        return new ConnexionResponse(jeton.valeur(), jeton.expiration(), versUtilisateurConnecte(utilisateur));
    }

    /** Informations de l'utilisateur dont l'identifiant est dans le jeton. */
    public UtilisateurConnecte moi(String idUtilisateur) {
        return versUtilisateurConnecte(trouverActif(idUtilisateur));
    }

    /** BF-08 : modification de son propre mot de passe. */
    public void changerMotDePasse(String idUtilisateur, ChangementMotDePasseRequest requete) {
        Utilisateur utilisateur = trouverActif(idUtilisateur);

        if (utilisateur.getMotDePasse() == null
                || !encodeur.matches(requete.motDePasseActuel(), utilisateur.getMotDePasse())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Le mot de passe actuel est incorrect.");
        }
        if (requete.motDePasseActuel().equals(requete.nouveauMotDePasse())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Le nouveau mot de passe doit être différent de l'actuel.");
        }
        utilisateur.setMotDePasse(encodeur.encode(requete.nouveauMotDePasse()));
        utilisateurs.save(utilisateur);
    }

    // ------------------------------------------------------------------

    private Utilisateur trouverActif(String idUtilisateur) {
        Utilisateur utilisateur = utilisateurs.findById(idUtilisateur)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Veuillez vous reconnecter."));
        if (!utilisateur.isActif()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Votre compte est désactivé.");
        }
        return utilisateur;
    }

    /** Ajoute le prénom et le nom lus dans le profil (etudiants ou formateurs). */
    private UtilisateurConnecte versUtilisateurConnecte(Utilisateur u) {
        String prenom = "Administrateur";
        String nom = "";
        if (u.getRole() != Role.ADMIN && u.getProfilId() != null) {
            String collection = u.getRole() == Role.FORMATEUR ? "formateurs" : "etudiants";
            Document profil = mongo.findById(u.getProfilId(), Document.class, collection);
            if (profil != null) {
                prenom = profil.getString("prenom");
                nom = profil.getString("nom");
            }
        }
        return new UtilisateurConnecte(u.getId(), u.getEmail(), u.getRole(), prenom, nom);
    }

    private static String normaliser(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
