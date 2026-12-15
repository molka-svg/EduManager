package edumanager.backend.service;

import java.time.Instant;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import edumanager.backend.exception.ApiException;
import edumanager.backend.model.Role;
import edumanager.backend.model.Utilisateur;
import edumanager.backend.repository.UtilisateurRepository;

/**
 * Le lien entre un profil (étudiant, formateur) et son compte de connexion (utilisateurs.profilId).
 * Partagé par EtudiantService et FormateurService pour que les deux restent toujours cohérents :
 * même e-mail, et compte actif si et seulement si le profil est ACTIF.
 */
@Component
public class ProfilComptes {

    private final UtilisateurRepository utilisateurs;
    private final PasswordEncoder encodeur;
    private final MongoTemplate mongo;

    public ProfilComptes(UtilisateurRepository utilisateurs, PasswordEncoder encodeur, MongoTemplate mongo) {
        this.utilisateurs = utilisateurs;
        this.encodeur = encodeur;
        this.mongo = mongo;
    }

    public Optional<Utilisateur> compteDe(String profilId) {
        return utilisateurs.findByProfilId(new ObjectId(profilId));
    }

    /**
     * RG-01 / RG-02 : l'e-mail doit être libre dans la collection du profil ET dans utilisateurs.
     * profilActuel : le profil modifié (null en création), à ignorer dans la vérification.
     *   db.etudiants.findOne({ email: ?, _id: { $ne: profilActuel } })
     *   db.utilisateurs.findOne({ email: ?, profilId: { $ne: profilActuel } })
     */
    public void verifierEmailLibre(String email, Class<?> typeProfil, String profilActuel) {
        Query profil = new Query(Criteria.where("email").is(email));
        Query compte = new Query(Criteria.where("email").is(email));
        if (profilActuel != null) {
            profil.addCriteria(Criteria.where("_id").ne(new ObjectId(profilActuel)));
            compte.addCriteria(Criteria.where("profilId").ne(new ObjectId(profilActuel)));
        }
        if (mongo.exists(profil, typeProfil) || mongo.exists(compte, Utilisateur.class)) {
            throw new ApiException(HttpStatus.CONFLICT, "Cette adresse e-mail est déjà utilisée.");
        }
    }

    public Utilisateur creerCompte(String email, Role role, String profilId, boolean actif, String motDePasse) {
        return utilisateurs.save(Utilisateur.builder()
                .email(email)
                .motDePasse(encodeur.encode(motDePasse))
                .role(role)
                .profilId(new ObjectId(profilId))
                .actif(actif)
                .dateCreation(Instant.now())
                .build());
    }

    /** Après une modification du profil : le compte suit son e-mail et son statut. */
    public void synchroniser(String profilId, String email, boolean actif) {
        compteDe(profilId).ifPresent(compte -> {
            compte.setEmail(email);
            compte.setActif(actif);
            utilisateurs.save(compte);
        });
    }

    public void supprimerCompte(String profilId) {
        compteDe(profilId).ifPresent(utilisateurs::delete);
    }
}
