package edumanager.backend.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.bson.types.ObjectId;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import edumanager.backend.dto.PageReponse;
import edumanager.backend.dto.compte.CompteResume;
import edumanager.backend.dto.compte.CreationCompteRequest;
import edumanager.backend.dto.compte.ModificationCompteRequest;
import edumanager.backend.dto.compte.ResumeComptes;
import edumanager.backend.exception.ApiException;
import edumanager.backend.model.Etudiant;
import edumanager.backend.model.Formateur;
import edumanager.backend.model.Niveau;
import edumanager.backend.model.Role;
import edumanager.backend.model.StatutProfil;
import edumanager.backend.model.Utilisateur;
import edumanager.backend.repository.EtudiantRepository;
import edumanager.backend.repository.FormateurRepository;
import edumanager.backend.repository.UtilisateurRepository;

/**
 * Gestion des comptes par l'administrateur (BF-07).
 * Un compte étudiant ou formateur est toujours relié à son profil (profilId) :
 * le service crée et modifie les deux ensemble pour qu'ils restent cohérents.
 */
@Service
public class CompteService {

    private static final String EMAIL_DEJA_UTILISE = "Un compte existe déjà avec cette adresse e-mail.";
    private static final int TAILLE_MAX = 100;

    private final UtilisateurRepository utilisateurs;
    private final EtudiantRepository etudiants;
    private final FormateurRepository formateurs;
    private final PasswordEncoder encodeur;
    private final MongoTemplate mongo;

    public CompteService(UtilisateurRepository utilisateurs, EtudiantRepository etudiants,
                         FormateurRepository formateurs, PasswordEncoder encodeur, MongoTemplate mongo) {
        this.utilisateurs = utilisateurs;
        this.etudiants = etudiants;
        this.formateurs = formateurs;
        this.encodeur = encodeur;
        this.mongo = mongo;
    }

    // =================================================================
    // Lecture
    // =================================================================

    /**
     * Liste paginée des comptes, avec recherche (e-mail, nom ou prénom) et filtres.
     * Requête MongoDB équivalente, par exemple :
     *   db.utilisateurs.find({ $and: [ { role: "ETUDIANT" },
     *       { $or: [ { email: /lina/i }, { profilId: { $in: [ ...profils dont le nom contient "lina" ] } } ] } ] })
     *     .sort({ dateCreation: -1 }).skip(0).limit(10)
     */
    public PageReponse<CompteResume> lister(String recherche, Role role, Boolean actif, int page, int taille) {
        int pageSure = Math.max(page, 0);
        int tailleSure = Math.min(Math.max(taille, 1), TAILLE_MAX);

        List<Criteria> conditions = new ArrayList<>();
        if (role != null) {
            conditions.add(Criteria.where("role").is(role));
        }
        if (actif != null) {
            conditions.add(Criteria.where("actif").is(actif));
        }
        if (recherche != null && !recherche.isBlank()) {
            Pattern motif = Pattern.compile(echapperRegex(recherche.trim()), Pattern.CASE_INSENSITIVE);
            List<ObjectId> profilsTrouves = profilsDontLeNomCorrespond(motif);
            conditions.add(new Criteria().orOperator(
                    Criteria.where("email").regex(motif),
                    Criteria.where("profilId").in(profilsTrouves)));
        }

        Query requete = conditions.isEmpty()
                ? new Query()
                : new Query(new Criteria().andOperator(conditions.toArray(Criteria[]::new)));

        long total = mongo.count(requete, Utilisateur.class);

        requete.with(Sort.by(Sort.Direction.DESC, "dateCreation"))
               .skip((long) pageSure * tailleSure)
               .limit(tailleSure);
        List<Utilisateur> comptes = mongo.find(requete, Utilisateur.class);

        return PageReponse.de(versResumes(comptes), pageSure, tailleSure, total);
    }

    public CompteResume consulter(String id) {
        return versResumes(List.of(trouver(id))).get(0);
    }

    public ResumeComptes resume() {
        return new ResumeComptes(
                utilisateurs.count(),
                utilisateurs.countByRole(Role.ADMIN),
                utilisateurs.countByRole(Role.FORMATEUR),
                utilisateurs.countByRole(Role.ETUDIANT),
                utilisateurs.countByActif(false));
    }

    // =================================================================
    // Création
    // =================================================================

    public CompteResume creer(CreationCompteRequest r) {
        String email = normaliserEmail(r.email());
        verifierChampsDuRole(r.role(), r.prenom(), r.nom(), r.niveau(), r.specialite());
        verifierEmailLibre(email, r.role(), null);

        // 1. Le profil d'abord, pour connaître son _id
        ObjectId profilId = switch (r.role()) {
            case ETUDIANT -> new ObjectId(etudiants.save(Etudiant.builder()
                    .nom(nettoyer(r.nom())).prenom(nettoyer(r.prenom())).email(email)
                    .niveau(r.niveau()).statut(StatutProfil.ACTIF).dateCreation(Instant.now())
                    .build()).getId());
            case FORMATEUR -> new ObjectId(formateurs.save(Formateur.builder()
                    .nom(nettoyer(r.nom())).prenom(nettoyer(r.prenom())).email(email)
                    .specialite(nettoyer(r.specialite())).statut(StatutProfil.ACTIF)
                    .build()).getId());
            case ADMIN -> null;
        };

        // 2. Puis le compte, relié au profil
        Utilisateur compte = Utilisateur.builder()
                .email(email)
                .motDePasse(encodeur.encode(r.motDePasse()))
                .role(r.role())
                .profilId(profilId)
                .actif(true)
                .dateCreation(Instant.now())
                .build();
        try {
            compte = utilisateurs.save(compte);
        } catch (DuplicateKeyException e) {
            // Deux créations simultanées avec le même e-mail : on annule le profil créé à l'étape 1
            supprimerProfil(r.role(), profilId);
            throw new ApiException(HttpStatus.CONFLICT, EMAIL_DEJA_UTILISE);
        }
        return consulter(compte.getId());
    }

    // =================================================================
    // Modification
    // =================================================================

    public CompteResume modifier(String id, ModificationCompteRequest r) {
        Utilisateur compte = trouver(id);
        String email = normaliserEmail(r.email());
        verifierChampsDuRole(compte.getRole(), r.prenom(), r.nom(), r.niveau(), r.specialite());
        if (!email.equals(compte.getEmail())) {
            verifierEmailLibre(email, compte.getRole(), compte.getProfilId());
        }

        try {
            // Le profil et le compte gardent toujours le même e-mail
            switch (compte.getRole()) {
                case ETUDIANT -> {
                    Etudiant etudiant = profilEtudiant(compte);
                    etudiant.setNom(nettoyer(r.nom()));
                    etudiant.setPrenom(nettoyer(r.prenom()));
                    etudiant.setNiveau(r.niveau());
                    etudiant.setEmail(email);
                    etudiants.save(etudiant);
                }
                case FORMATEUR -> {
                    Formateur formateur = profilFormateur(compte);
                    formateur.setNom(nettoyer(r.nom()));
                    formateur.setPrenom(nettoyer(r.prenom()));
                    formateur.setSpecialite(nettoyer(r.specialite()));
                    formateur.setEmail(email);
                    formateurs.save(formateur);
                }
                case ADMIN -> { /* pas de profil */ }
            }
            compte.setEmail(email);
            utilisateurs.save(compte);
        } catch (DuplicateKeyException e) {
            throw new ApiException(HttpStatus.CONFLICT, EMAIL_DEJA_UTILISE);
        }
        return consulter(id);
    }

    /** Activation / désactivation. Un compte désactivé ne peut plus se connecter. */
    public CompteResume changerStatut(String id, boolean actif, String idAdministrateurConnecte) {
        Utilisateur compte = trouver(id);
        if (!actif && compte.getId().equals(idAdministrateurConnecte)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Vous ne pouvez pas désactiver votre propre compte.");
        }
        if (!actif && compte.getRole() == Role.ADMIN && compte.isActif()
                && utilisateurs.countByRoleAndActif(Role.ADMIN, true) <= 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Il doit toujours rester au moins un administrateur actif.");
        }

        compte.setActif(actif);
        utilisateurs.save(compte);

        // Le statut du profil suit celui du compte
        StatutProfil statut = actif ? StatutProfil.ACTIF : StatutProfil.INACTIF;
        if (compte.getRole() == Role.ETUDIANT) {
            Etudiant etudiant = profilEtudiant(compte);
            etudiant.setStatut(statut);
            etudiants.save(etudiant);
        } else if (compte.getRole() == Role.FORMATEUR) {
            Formateur formateur = profilFormateur(compte);
            formateur.setStatut(statut);
            formateurs.save(formateur);
        }
        return consulter(id);
    }

    /** L'administrateur attribue un mot de passe provisoire (mot de passe oublié). */
    public void reinitialiserMotDePasse(String id, String nouveauMotDePasse) {
        Utilisateur compte = trouver(id);
        compte.setMotDePasse(encodeur.encode(nouveauMotDePasse));
        utilisateurs.save(compte);
    }

    // =================================================================
    // Outils
    // =================================================================

    private Utilisateur trouver(String id) {
        return utilisateurs.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ce compte n'existe pas."));
    }

    private Etudiant profilEtudiant(Utilisateur compte) {
        return etudiants.findById(compte.getProfilId().toHexString())
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "Le profil étudiant de ce compte est introuvable."));
    }

    private Formateur profilFormateur(Utilisateur compte) {
        return formateurs.findById(compte.getProfilId().toHexString())
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "Le profil formateur de ce compte est introuvable."));
    }

    /** Champs obligatoires selon le rôle (un étudiant a un niveau, un formateur une spécialité). */
    private static void verifierChampsDuRole(Role role, String prenom, String nom,
                                             Niveau niveau, String specialite) {
        if (role == Role.ADMIN) return;
        if (estVide(prenom)) throw new ApiException(HttpStatus.BAD_REQUEST, "Le prénom est obligatoire.");
        if (estVide(nom)) throw new ApiException(HttpStatus.BAD_REQUEST, "Le nom est obligatoire.");
        if (role == Role.ETUDIANT && niveau == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Le niveau est obligatoire pour un étudiant.");
        }
        if (role == Role.FORMATEUR && estVide(specialite)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La spécialité est obligatoire pour un formateur.");
        }
    }

    /**
     * L'e-mail doit être libre dans "utilisateurs" et dans la collection du profil
     * (RG-01 et RG-02 : e-mails étudiants et formateurs uniques).
     * profilActuel : le profil du compte modifié, à ignorer dans la vérification.
     */
    private void verifierEmailLibre(String email, Role role, ObjectId profilActuel) {
        if (utilisateurs.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, EMAIL_DEJA_UTILISE);
        }
        Query memeEmail = new Query(Criteria.where("email").is(email));
        if (profilActuel != null) {
            memeEmail.addCriteria(Criteria.where("_id").ne(profilActuel));
        }
        boolean pris = switch (role) {
            case ETUDIANT -> mongo.exists(memeEmail, Etudiant.class);
            case FORMATEUR -> mongo.exists(memeEmail, Formateur.class);
            case ADMIN -> false;
        };
        if (pris) {
            throw new ApiException(HttpStatus.CONFLICT, "Un profil utilise déjà cette adresse e-mail.");
        }
    }

    private void supprimerProfil(Role role, ObjectId profilId) {
        if (profilId == null) return;
        if (role == Role.ETUDIANT) etudiants.deleteById(profilId.toHexString());
        if (role == Role.FORMATEUR) formateurs.deleteById(profilId.toHexString());
    }

    /** Identifiants des étudiants et formateurs dont le nom ou le prénom correspond à la recherche. */
    private List<ObjectId> profilsDontLeNomCorrespond(Pattern motif) {
        Query parNom = new Query(new Criteria().orOperator(
                Criteria.where("nom").regex(motif),
                Criteria.where("prenom").regex(motif)));
        parNom.fields().include("_id");
        List<ObjectId> ids = new ArrayList<>();
        mongo.find(parNom, Etudiant.class).forEach(e -> ids.add(new ObjectId(e.getId())));
        mongo.find(parNom, Formateur.class).forEach(f -> ids.add(new ObjectId(f.getId())));
        return ids;
    }

    /**
     * Ajoute prénom, nom, niveau ou spécialité aux comptes.
     * Les profils sont chargés en 2 requêtes ($in) au lieu d'une par compte.
     */
    private List<CompteResume> versResumes(List<Utilisateur> comptes) {
        List<String> idsEtudiants = idsProfils(comptes, Role.ETUDIANT);
        List<String> idsFormateurs = idsProfils(comptes, Role.FORMATEUR);

        Map<String, Etudiant> etudiantsParId = etudiants.findAllById(idsEtudiants).stream()
                .collect(Collectors.toMap(Etudiant::getId, Function.identity()));
        Map<String, Formateur> formateursParId = formateurs.findAllById(idsFormateurs).stream()
                .collect(Collectors.toMap(Formateur::getId, Function.identity()));

        return comptes.stream().map(u -> {
            String profilId = u.getProfilId() == null ? null : u.getProfilId().toHexString();
            String prenom = "Administrateur", nom = "", specialite = null;
            Niveau niveau = null;
            if (u.getRole() == Role.ETUDIANT && etudiantsParId.containsKey(profilId)) {
                Etudiant e = etudiantsParId.get(profilId);
                prenom = e.getPrenom(); nom = e.getNom(); niveau = e.getNiveau();
            } else if (u.getRole() == Role.FORMATEUR && formateursParId.containsKey(profilId)) {
                Formateur f = formateursParId.get(profilId);
                prenom = f.getPrenom(); nom = f.getNom(); specialite = f.getSpecialite();
            }
            return new CompteResume(u.getId(), u.getEmail(), u.getRole(), u.isActif(), u.getDateCreation(),
                    profilId, prenom, nom, niveau, specialite, u.getGoogleId() != null);
        }).toList();
    }

    private static List<String> idsProfils(List<Utilisateur> comptes, Role role) {
        return comptes.stream()
                .filter(u -> u.getRole() == role && u.getProfilId() != null)
                .map(u -> u.getProfilId().toHexString())
                .toList();
    }

    /** Les caractères spéciaux des expressions régulières sont neutralisés : "a.b" cherche vraiment "a.b". */
    private static String echapperRegex(String texte) {
        return texte.replaceAll("[.*+?^${}()|\\[\\]\\\\/-]", "\\\\$0");
    }

    private static String normaliserEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String nettoyer(String texte) {
        return texte == null ? null : texte.trim().replaceAll("\\s+", " ");
    }

    private static boolean estVide(String texte) {
        return texte == null || texte.isBlank();
    }
}
