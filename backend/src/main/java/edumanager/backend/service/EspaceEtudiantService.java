package edumanager.backend.service;

import static org.springframework.data.mongodb.core.aggregation.Aggregation.limit;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.lookup;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.match;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.newAggregation;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.skip;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.sort;
import static org.springframework.data.mongodb.core.aggregation.Aggregation.unwind;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.AggregationOptions;
import org.springframework.data.mongodb.core.query.Collation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import edumanager.backend.dto.PageReponse;
import edumanager.backend.dto.espaceetudiant.FormationCatalogue;
import edumanager.backend.dto.espaceetudiant.FormationCatalogue.Disponibilite;
import edumanager.backend.dto.espaceetudiant.FormationDetail;
import edumanager.backend.dto.espaceetudiant.FormationDetail.EtapeFormation;
import edumanager.backend.dto.espaceetudiant.MesNotes;
import edumanager.backend.dto.espaceetudiant.MesNotes.FormationNotee;
import edumanager.backend.dto.espaceetudiant.MesNotes.NoteEtape;
import edumanager.backend.dto.espaceetudiant.MesNotes.Resultat;
import edumanager.backend.dto.espaceetudiant.MonInscription;
import edumanager.backend.dto.espaceetudiant.MonInscription.Periode;
import edumanager.backend.dto.espaceetudiant.TableauDeBordEtudiant;
import edumanager.backend.exception.ApiException;
import edumanager.backend.model.Formation;
import edumanager.backend.model.Inscription;
import edumanager.backend.model.Role;
import edumanager.backend.model.StatutFormation;
import edumanager.backend.model.StatutInscription;
import edumanager.backend.model.Utilisateur;
import edumanager.backend.repository.UtilisateurRepository;

/**
 * Espace de l'étudiant connecté : catalogue, inscriptions, notes et tableau de bord
 * (BF-30, BF-34 à BF-37, BF-40, BF-43, BF-47, BF-54, BF-66).
 *
 * RG-06 : l'étudiant est TOUJOURS identifié par son jeton JWT (claim "sub" = identifiant du compte),
 * jamais par un identifiant passé dans l'URL. Il ne peut donc lire ou modifier que ses propres données.
 *
 * L'inscription et l'annulation réutilisent InscriptionService (réservation atomique des places, RG-04),
 * pour que les mêmes règles s'appliquent à l'administrateur et à l'étudiant.
 */
@Service
public class EspaceEtudiantService {

    private static final int TAILLE_MAX = 50;
    /** Une formation est validée si sa moyenne est au moins égale à 10 / 20. */
    private static final double SEUIL_VALIDATION = 10.0;
    /** Tris autorisés du catalogue (BF-37) : valeur du paramètre "tri" -> ordre MongoDB. */
    private static final Map<String, Sort> TRIS = Map.of(
            "date", Sort.by(Sort.Direction.ASC, "dateDebut"),
            "prix", Sort.by(Sort.Direction.ASC, "prix"),
            "prix-desc", Sort.by(Sort.Direction.DESC, "prix"),
            "titre", Sort.by(Sort.Direction.ASC, "titre"),
            "inscrits", Sort.by(Sort.Direction.DESC, "nbInscrits"));

    private final MongoTemplate mongo;
    private final UtilisateurRepository utilisateurs;
    private final InscriptionService inscriptions;

    public EspaceEtudiantService(MongoTemplate mongo, UtilisateurRepository utilisateurs,
                                 InscriptionService inscriptions) {
        this.mongo = mongo;
        this.utilisateurs = utilisateurs;
        this.inscriptions = inscriptions;
    }

    // =================================================================
    // Identité (RG-06)
    // =================================================================

    /** Profil étudiant relié au compte connecté (utilisateurs.profilId). */
    private ObjectId etudiantConnecte(String idCompte) {
        Utilisateur compte = utilisateurs.findById(idCompte)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Veuillez vous reconnecter."));
        if (compte.getRole() != Role.ETUDIANT || compte.getProfilId() == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cet espace est réservé aux étudiants.");
        }
        return compte.getProfilId();
    }

    // =================================================================
    // Catalogue (BF-30, BF-35, BF-36, BF-37)
    // =================================================================

    /**
     * Pipeline exécuté (exemple : recherche "data", catégorie, prix maximum 700, tri par prix) :
     *   db.formations.aggregate([
     *     { $match: { $and: [ { statut: { $ne: "ARCHIVEE" } },
     *                         { $or: [ { titre: /data/i }, { description: /data/i }, { categorie: /data/i } ] },
     *                         { categorie: "Data et IA" },
     *                         { prix: { $lte: 700 } } ] } },
     *     { $sort: { prix: 1, _id: 1 } }, { $skip: 0 }, { $limit: 9 },
     *     { $lookup: { from: "formateurs", localField: "formateurId", foreignField: "_id", as: "formateur" } },
     *     { $unwind: { path: "$formateur", preserveNullAndEmptyArrays: true } } ])
     * L'index { categorie: 1, prix: 1 } sert les filtres catégorie + prix.
     * Les formations archivées n'apparaissent plus dans le catalogue (BF-33).
     */
    public PageReponse<FormationCatalogue> catalogue(String idCompte, String recherche, String categorie,
                                                     Double prixMin, Double prixMax, boolean aVenir,
                                                     boolean disponibles, String tri, int page, int taille) {
        ObjectId etudiantId = etudiantConnecte(idCompte);
        int pageSure = Math.max(page, 0);
        int tailleSure = Math.min(Math.max(taille, 1), TAILLE_MAX);
        Sort ordre = TRIS.get(Textes.estVide(tri) ? "date" : tri);
        if (ordre == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Le paramètre « tri » n'est pas valide.");
        }
        if (prixMin != null && prixMax != null && prixMin > prixMax) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Le prix minimum dépasse le prix maximum.");
        }

        List<Criteria> conditions = new ArrayList<>();
        conditions.add(Criteria.where("statut").ne(StatutFormation.ARCHIVEE));
        if (!Textes.estVide(recherche)) {
            Pattern motif = Textes.motifRecherche(recherche);   // caractères spéciaux neutralisés
            conditions.add(new Criteria().orOperator(
                    Criteria.where("titre").regex(motif),
                    Criteria.where("description").regex(motif),
                    Criteria.where("categorie").regex(motif)));
        }
        if (!Textes.estVide(categorie)) {
            conditions.add(Criteria.where("categorie").is(categorie.trim()));
        }
        if (prixMin != null || prixMax != null) {
            Criteria prix = Criteria.where("prix");
            if (prixMin != null) prix = prix.gte(prixMin);
            if (prixMax != null) prix = prix.lte(prixMax);
            conditions.add(prix);
        }
        if (aVenir || disponibles) {
            // Formations qui n'ont pas encore commencé : { dateDebut: { $gt: maintenant } }
            conditions.add(Criteria.where("dateDebut").gt(new Date()));
        }
        if (disponibles) {
            // Inscription encore possible : en plus, il reste des places
            conditions.add(Criteria.where("statut").is(StatutFormation.OUVERTE));
        }
        Criteria filtre = new Criteria().andOperator(conditions.toArray(Criteria[]::new));

        long total = mongo.count(new Query(filtre), Formation.class);

        List<Document> lignes = mongo.aggregate(newAggregation(
                match(filtre),
                sort(ordre.and(Sort.by("_id"))),
                skip((long) pageSure * tailleSure),
                limit(tailleSure),
                lookup("formateurs", "formateurId", "_id", "formateur"),
                unwind("formateur", true))
                // Tri alphabétique à la française (majuscules, accents)
                .withOptions(AggregationOptions.builder().collation(Collation.of("fr")).build()),
                "formations", Document.class).getMappedResults();

        Set<String> inscrit = formationsInscrites(etudiantId);
        Instant maintenant = Instant.now();
        return PageReponse.de(lignes.stream().map(f -> versCatalogue(f, inscrit, maintenant)).toList(),
                pageSure, tailleSure, total);
    }

    /** Catégories du catalogue, pour le filtre : db.formations.distinct("categorie", { statut: { $ne: "ARCHIVEE" } }) */
    public List<String> categories() {
        return mongo.findDistinct(new Query(Criteria.where("statut").ne(StatutFormation.ARCHIVEE)),
                        "categorie", Formation.class, String.class)
                .stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    // =================================================================
    // Détail d'une formation (BF-34)
    // =================================================================

    public FormationDetail detail(String idCompte, String formationId) {
        ObjectId etudiantId = etudiantConnecte(idCompte);
        ObjectId id = objectId(formationId);

        List<Document> r = mongo.aggregate(newAggregation(
                match(Criteria.where("_id").is(id)),
                lookup("formateurs", "formateurId", "_id", "formateur"),
                unwind("formateur", true)),
                "formations", Document.class).getMappedResults();
        if (r.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Cette formation n'existe pas.");
        Document f = r.get(0);

        Inscription active = mongo.findOne(new Query(Criteria.where("etudiantId").is(etudiantId)
                .and("formationId").is(id).and("statut").is(StatutInscription.ACTIVE)), Inscription.class);
        // Une formation archivée n'est plus proposée, sauf à un étudiant qui y est inscrit
        if (StatutFormation.ARCHIVEE.name().equals(f.getString("statut")) && active == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Cette formation n'est plus proposée.");
        }

        Instant maintenant = Instant.now();
        FormationCatalogue formation = versCatalogue(f,
                active == null ? Set.of() : Set.of(formationId), maintenant);
        Document formateur = f.get("formateur", Document.class);
        Instant debut = instant(f.getDate("dateDebut"));
        return new FormationDetail(
                formation,
                formateur == null ? null : formateur.getString("specialite"),
                etapes(f).stream().map(e -> new EtapeFormation(
                        entier(e, "ordre"), e.getString("code"), e.getString("libelle"), entier(e, "coefficient")))
                        .toList(),
                active == null ? null : active.getId(),
                active != null && debut != null && debut.isAfter(maintenant));
    }

    // =================================================================
    // Inscription (BF-40, BF-41, BF-42) et annulation (BF-43, RG-10)
    // =================================================================

    public MonInscription inscrire(String idCompte, String formationId) {
        ObjectId etudiantId = etudiantConnecte(idCompte);
        ObjectId id = objectId(formationId);
        // BF-41 vérifié ici pour un message à la 2e personne ; l'index unique reste la garantie finale
        boolean dejaInscrit = mongo.exists(new Query(Criteria.where("etudiantId").is(etudiantId)
                .and("formationId").is(id).and("statut").is(StatutInscription.ACTIVE)), Inscription.class);
        if (dejaInscrit) {
            throw new ApiException(HttpStatus.CONFLICT, "Vous êtes déjà inscrit(e) à cette formation.");
        }
        // Mêmes règles que pour l'administrateur : formation archivée, commencée ou complète (RG-04)
        String inscriptionId = inscriptions.inscrire(etudiantId.toHexString(), formationId).id();
        return uneInscription(etudiantId, objectId(inscriptionId));
    }

    public MonInscription annuler(String idCompte, String inscriptionId) {
        ObjectId etudiantId = etudiantConnecte(idCompte);
        ObjectId id = objectId(inscriptionId);
        // L'inscription doit appartenir à l'étudiant connecté. Sinon : 404, sans dire qu'elle existe.
        boolean sienne = mongo.exists(new Query(Criteria.where("_id").is(id).and("etudiantId").is(etudiantId)),
                Inscription.class);
        if (!sienne) throw new ApiException(HttpStatus.NOT_FOUND, "Cette inscription n'existe pas.");
        inscriptions.annuler(inscriptionId);   // refuse si la formation a commencé (RG-10)
        return uneInscription(etudiantId, id);
    }

    // =================================================================
    // Mes inscriptions (BF-47)
    // =================================================================

    /**
     *   db.inscriptions.aggregate([
     *     { $match:  { etudiantId: ObjectId("...") } },
     *     { $lookup: { from: "formations", localField: "formationId", foreignField: "_id", as: "formation" } },
     *     { $unwind: "$formation" },
     *     { $lookup: { from: "formateurs", localField: "formation.formateurId", foreignField: "_id", as: "formateur" } },
     *     { $unwind: { path: "$formateur", preserveNullAndEmptyArrays: true } },
     *     { $sort:   { "formation.dateDebut": -1 } } ])
     * L'index { etudiantId: 1, formationId: 1 } sert le $match (préfixe etudiantId).
     */
    public List<MonInscription> mesInscriptions(String idCompte) {
        ObjectId etudiantId = etudiantConnecte(idCompte);
        Instant maintenant = Instant.now();
        return inscriptionsAvecFormation(Criteria.where("etudiantId").is(etudiantId)).stream()
                .map(d -> versMonInscription(d, maintenant)).toList();
    }

    // =================================================================
    // Mes notes (BF-54)
    // =================================================================

    public MesNotes mesNotes(String idCompte) {
        ObjectId etudiantId = etudiantConnecte(idCompte);
        return notesDe(etudiantId);
    }

    /** Notes d'un étudiant désigné par son profil (relevé PDF demandé par l'administration). */
    public MesNotes notesEtudiant(ObjectId etudiantId) {
        return notesDe(etudiantId);
    }

    /**
     * Notes des inscriptions ACTIVES, étape par étape. La note d'une étape est retrouvée par son code
     * (inscriptions.notes[].etape = formations.etapes[].code).
     * Moyenne d'une formation = Σ (note × coefficient) / Σ coefficients des étapes notées.
     * Moyenne générale = moyenne des formations notées, arrondie à 2 décimales
     * (même règle que la fiche étudiant de l'administration).
     */
    private MesNotes notesDe(ObjectId etudiantId) {
        List<Document> lignes = inscriptionsAvecFormation(Criteria.where("etudiantId").is(etudiantId)
                .and("statut").is(StatutInscription.ACTIVE));

        List<FormationNotee> formations = new ArrayList<>();
        double somme = 0;
        int nbMoyennes = 0;
        for (Document d : lignes) {
            Document f = d.get("formation", Document.class);
            Map<String, Double> notesParEtape = new HashMap<>();
            for (Document n : d.getList("notes", Document.class, List.of())) {
                if (n.get("valeur") instanceof Number v) notesParEtape.put(n.getString("etape"), v.doubleValue());
            }

            List<NoteEtape> etapes = etapes(f).stream().map(e -> new NoteEtape(
                    entier(e, "ordre"), e.getString("code"), e.getString("libelle"), entier(e, "coefficient"),
                    notesParEtape.get(e.getString("code")))).toList();
            int notees = (int) etapes.stream().filter(e -> e.note() != null).count();
            Double moyenne = d.get("moyenne") instanceof Number m ? m.doubleValue() : moyennePonderee(etapes);

            Resultat resultat;
            if (notees == 0) resultat = Resultat.SANS_NOTE;
            else if (notees < etapes.size()) resultat = Resultat.EN_COURS;
            else resultat = moyenne != null && moyenne >= SEUIL_VALIDATION ? Resultat.VALIDEE : Resultat.NON_VALIDEE;

            if (moyenne != null) {
                somme += moyenne;
                nbMoyennes++;
            }
            formations.add(new FormationNotee(
                    d.getObjectId("_id").toHexString(),
                    f.getObjectId("_id").toHexString(),
                    f.getString("titre"),
                    nomFormateur(d.get("formateur", Document.class)),
                    instant(f.getDate("dateDebut")),
                    instant(f.getDate("dateFin")),
                    etapes, notees, moyenne, resultat));
        }
        Double moyenneGenerale = nbMoyennes == 0 ? null : arrondi2(somme / nbMoyennes);
        return new MesNotes(moyenneGenerale,
                compter(formations, Resultat.VALIDEE),
                compter(formations, Resultat.NON_VALIDEE),
                compter(formations, Resultat.EN_COURS),
                formations);
    }

    // =================================================================
    // Tableau de bord (BF-66)
    // =================================================================

    public TableauDeBordEtudiant tableauDeBord(String idCompte) {
        ObjectId etudiantId = etudiantConnecte(idCompte);
        Instant maintenant = Instant.now();
        List<MonInscription> actives = inscriptionsAvecFormation(Criteria.where("etudiantId").is(etudiantId)
                .and("statut").is(StatutInscription.ACTIVE)).stream()
                .map(d -> versMonInscription(d, maintenant)).toList();
        Map<Periode, List<MonInscription>> parPeriode = actives.stream()
                .collect(Collectors.groupingBy(MonInscription::periode));

        List<MonInscription> aVenir = parPeriode.getOrDefault(Periode.A_VENIR, List.of());
        List<MonInscription> enCours = parPeriode.getOrDefault(Periode.EN_COURS, List.of());
        MesNotes notes = notesDe(etudiantId);
        return new TableauDeBordEtudiant(
                aVenir.size(),
                enCours.size(),
                parPeriode.getOrDefault(Periode.TERMINEE, List.of()).size(),
                notes.formationsValidees(),
                notes.moyenneGenerale(),
                aVenir.stream().sorted(Comparator.comparing(MonInscription::dateDebut)).limit(3).toList(),
                enCours.stream().sorted(Comparator.comparing(MonInscription::dateFin)).toList());
    }

    // =================================================================
    // Outils
    // =================================================================

    /** Inscriptions de l'étudiant avec leur formation et leur formateur (jointures $lookup). */
    private List<Document> inscriptionsAvecFormation(Criteria filtre) {
        return mongo.aggregate(newAggregation(
                match(filtre),
                lookup("formations", "formationId", "_id", "formation"),
                unwind("formation"),
                lookup("formateurs", "formation.formateurId", "_id", "formateur"),
                unwind("formateur", true),
                sort(Sort.by(Sort.Direction.DESC, "formation.dateDebut").and(Sort.by("_id")))),
                "inscriptions", Document.class).getMappedResults();
    }

    private MonInscription uneInscription(ObjectId etudiantId, ObjectId inscriptionId) {
        List<Document> r = inscriptionsAvecFormation(Criteria.where("_id").is(inscriptionId)
                .and("etudiantId").is(etudiantId));
        if (r.isEmpty()) throw new ApiException(HttpStatus.NOT_FOUND, "Cette inscription n'existe pas.");
        return versMonInscription(r.get(0), Instant.now());
    }

    /** _id (texte) des formations où l'étudiant a une inscription ACTIVE. */
    private Set<String> formationsInscrites(ObjectId etudiantId) {
        Query q = new Query(Criteria.where("etudiantId").is(etudiantId).and("statut").is(StatutInscription.ACTIVE));
        q.fields().include("formationId");
        return mongo.find(q, Inscription.class).stream()
                .map(i -> i.getFormationId().toHexString()).collect(Collectors.toSet());
    }

    private FormationCatalogue versCatalogue(Document f, Set<String> formationsInscrites, Instant maintenant) {
        String id = f.getObjectId("_id").toHexString();
        int capacite = entier(f, "capaciteMax");
        int inscrits = entier(f, "nbInscrits");
        int places = Math.max(capacite - inscrits, 0);
        Instant debut = instant(f.getDate("dateDebut"));

        Disponibilite dispo;
        if (formationsInscrites.contains(id)) dispo = Disponibilite.INSCRIT;
        else if (debut == null || !debut.isAfter(maintenant)) dispo = Disponibilite.COMMENCEE;
        else if (places == 0 || !StatutFormation.OUVERTE.name().equals(f.getString("statut"))) dispo = Disponibilite.COMPLETE;
        else dispo = Disponibilite.OUVERTE;

        return new FormationCatalogue(
                id,
                f.getString("titre"),
                f.getString("description"),
                f.getString("categorie"),
                f.get("prix") instanceof Number p ? p.doubleValue() : null,
                f.get("duree") instanceof Number du ? du.intValue() : null,
                capacite,
                inscrits,
                places,
                debut,
                instant(f.getDate("dateFin")),
                StatutFormation.valueOf(f.getString("statut")),
                nomFormateur(f.get("formateur", Document.class)),
                etapes(f).size(),
                dispo);
    }

    private MonInscription versMonInscription(Document d, Instant maintenant) {
        Document f = d.get("formation", Document.class);
        Instant debut = instant(f.getDate("dateDebut"));
        Instant fin = instant(f.getDate("dateFin"));
        StatutInscription statut = StatutInscription.valueOf(d.getString("statut"));
        Periode periode = debut != null && debut.isAfter(maintenant) ? Periode.A_VENIR
                : fin != null && fin.isBefore(maintenant) ? Periode.TERMINEE : Periode.EN_COURS;
        return new MonInscription(
                d.getObjectId("_id").toHexString(),
                f.getObjectId("_id").toHexString(),
                f.getString("titre"),
                f.getString("categorie"),
                nomFormateur(d.get("formateur", Document.class)),
                debut,
                fin,
                instant(d.getDate("dateInscription")),
                statut,
                periode,
                d.get("moyenne") instanceof Number m ? m.doubleValue() : null,
                statut == StatutInscription.ACTIVE && periode == Periode.A_VENIR);
    }

    /** Étapes d'une formation, dans l'ordre. */
    private static List<Document> etapes(Document formation) {
        return formation.getList("etapes", Document.class, List.of()).stream()
                .sorted(Comparator.comparingInt(e -> entier(e, "ordre"))).toList();
    }

    private static Double moyennePonderee(List<NoteEtape> etapes) {
        double points = 0;
        int coefficients = 0;
        for (NoteEtape e : etapes) {
            if (e.note() == null) continue;
            points += e.note() * e.coefficient();
            coefficients += e.coefficient();
        }
        return coefficients == 0 ? null : arrondi2(points / coefficients);
    }

    private static int compter(List<FormationNotee> formations, Resultat resultat) {
        return (int) formations.stream().filter(f -> f.resultat() == resultat).count();
    }

    private static String nomFormateur(Document formateur) {
        return formateur == null ? null : formateur.getString("prenom") + " " + formateur.getString("nom");
    }

    private static int entier(Document d, String champ) {
        return d.get(champ) instanceof Number n ? n.intValue() : 0;
    }

    private static double arrondi2(double x) {
        return Math.round(x * 100) / 100.0;
    }

    private static ObjectId objectId(String id) {
        if (id == null || !ObjectId.isValid(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Identifiant inconnu.");
        }
        return new ObjectId(id);
    }

    private static Instant instant(Date date) {
        return date == null ? null : date.toInstant();
    }
}
