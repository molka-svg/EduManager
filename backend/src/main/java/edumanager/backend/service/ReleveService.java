package edumanager.backend.service;

import java.text.Normalizer;
import java.util.Locale;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import edumanager.backend.exception.ApiException;
import edumanager.backend.model.Etudiant;
import edumanager.backend.model.Role;
import edumanager.backend.model.Utilisateur;
import edumanager.backend.repository.UtilisateurRepository;

/**
 * Relevé de notes en PDF (BF-71).
 *  - l'étudiant télécharge SON relevé : son identité vient du jeton, jamais de l'URL (RG-06) ;
 *  - l'administrateur peut télécharger celui de n'importe quel étudiant depuis sa fiche.
 */
@Service
public class ReleveService {

    /** Le fichier produit et le nom proposé au téléchargement. */
    public record Releve(String nomFichier, byte[] contenu) {
    }

    private final MongoTemplate mongo;
    private final UtilisateurRepository utilisateurs;
    private final EspaceEtudiantService espaceEtudiant;

    public ReleveService(MongoTemplate mongo, UtilisateurRepository utilisateurs, EspaceEtudiantService espaceEtudiant) {
        this.mongo = mongo;
        this.utilisateurs = utilisateurs;
        this.espaceEtudiant = espaceEtudiant;
    }

    /** Relevé de l'étudiant connecté. */
    public Releve duCompte(String idCompte) {
        Utilisateur compte = utilisateurs.findById(idCompte)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Veuillez vous reconnecter."));
        if (compte.getRole() != Role.ETUDIANT || compte.getProfilId() == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cet espace est réservé aux étudiants.");
        }
        return releve(compte.getProfilId());
    }

    /** Relevé d'un étudiant, pour l'administration. */
    public Releve deLEtudiant(String etudiantId) {
        if (etudiantId == null || !ObjectId.isValid(etudiantId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Cet étudiant n'existe pas.");
        }
        return releve(new ObjectId(etudiantId));
    }

    private Releve releve(ObjectId etudiantId) {
        Etudiant etudiant = mongo.findById(etudiantId, Etudiant.class);
        if (etudiant == null) throw new ApiException(HttpStatus.NOT_FOUND, "Cet étudiant n'existe pas.");
        byte[] pdf = ReleveNotesPdf.generer(etudiant, espaceEtudiant.notesEtudiant(etudiantId));
        return new Releve(nomFichier(etudiant), pdf);
    }

    /** "Léa Dupont-Martin" -> "releve-notes-lea-dupont-martin.pdf" */
    private static String nomFichier(Etudiant e) {
        String nom = Normalizer.normalize(e.getPrenom() + "-" + e.getNom(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return "releve-notes" + (nom.isEmpty() ? "" : "-" + nom) + ".pdf";
    }
}
