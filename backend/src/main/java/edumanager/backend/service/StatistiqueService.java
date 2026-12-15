package edumanager.backend.service;

import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Service;

import edumanager.backend.dto.statistique.Statistiques;
import edumanager.backend.dto.statistique.Statistiques.CategorieFormations;
import edumanager.backend.dto.statistique.Statistiques.InscriptionsFormation;
import edumanager.backend.dto.statistique.Statistiques.InscriptionsMois;
import edumanager.backend.dto.statistique.Statistiques.MeilleurEtudiant;
import edumanager.backend.dto.statistique.Statistiques.Totaux;

/**
 * Statistiques de l'administrateur (BF-60 à BF-65).
 * Chaque indicateur est une agrégation MongoDB, écrite ici dans sa syntaxe d'origine
 * (Document.parse) : on peut la copier telle quelle dans mongosh ou Compass pour la tester.
 */
@Service
public class StatistiqueService {

    private final MongoTemplate mongo;

    public StatistiqueService(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    public Statistiques calculer() {
        return new Statistiques(
                totaux(),
                prixMoyen(),
                noteMoyenne(),
                tauxRemplissage(),
                inscriptionsParFormation(),
                formationsParCategorie(),
                top5Formations(),
                top5Etudiants(),
                inscriptionsParMois());
    }

    // ---------------------------------------------------------------
    // BF-60 : totaux (countDocuments, servi par les index)
    // ---------------------------------------------------------------
    private Totaux totaux() {
        return new Totaux(
                compter("etudiants", new Document()),
                compter("formateurs", new Document()),
                compter("formations", new Document()),
                compter("inscriptions", new Document("statut", "ACTIVE")),
                compter("inscriptions", new Document("statut", "ANNULEE")));
    }

    // ---------------------------------------------------------------
    // BF-61 : nombre d'inscriptions actives par formation (graphique en barres)
    // Part des formations pour inclure celles qui n'ont aucun inscrit.
    // ---------------------------------------------------------------
    private List<InscriptionsFormation> inscriptionsParFormation() {
        return executer("formations", """
                { $match: { statut: { $ne: "ARCHIVEE" } } }""", """
                { $lookup: {
                    from: "inscriptions",
                    let: { idFormation: "$_id" },
                    pipeline: [
                      { $match: { $expr: { $and: [ { $eq: ["$formationId", "$$idFormation"] },
                                                   { $eq: ["$statut", "ACTIVE"] } ] } } },
                      { $count: "n" } ],
                    as: "actives" } }""", """
                { $project: { titre: 1, categorie: 1, capaciteMax: 1,
                              nbInscrits: { $ifNull: [ { $first: "$actives.n" }, 0 ] } } }""", """
                { $sort: { nbInscrits: -1, titre: 1 } }""")
                .stream().map(StatistiqueService::versInscriptionsFormation).toList();
    }

    // ---------------------------------------------------------------
    // BF-64 : Top 5 des formations les plus demandées
    // ---------------------------------------------------------------
    private List<InscriptionsFormation> top5Formations() {
        return executer("inscriptions", """
                { $match: { statut: "ACTIVE" } }""", """
                { $group: { _id: "$formationId", nbInscrits: { $sum: 1 } } }""", """
                { $sort: { nbInscrits: -1 } }""", """
                { $limit: 5 }""", """
                { $lookup: { from: "formations", localField: "_id", foreignField: "_id", as: "formation" } }""", """
                { $unwind: "$formation" }""", """
                { $project: { nbInscrits: 1, titre: "$formation.titre", categorie: "$formation.categorie",
                              capaciteMax: "$formation.capaciteMax" } }""")
                .stream().map(StatistiqueService::versInscriptionsFormation).toList();
    }

    // ---------------------------------------------------------------
    // BF-62 : nombre de formations par catégorie (graphique circulaire)
    // ---------------------------------------------------------------
    private List<CategorieFormations> formationsParCategorie() {
        return executer("formations", """
                { $group: { _id: "$categorie", nbFormations: { $sum: 1 } } }""", """
                { $sort: { nbFormations: -1, _id: 1 } }""")
                .stream().map(d -> new CategorieFormations(d.getString("_id"), nombre(d, "nbFormations"))).toList();
    }

    // ---------------------------------------------------------------
    // BF-63 : prix moyen des formations et note moyenne générale
    // ---------------------------------------------------------------
    private Double prixMoyen() {
        List<Document> r = executer("formations", """
                { $group: { _id: null, prixMoyen: { $avg: "$prix" } } }""");
        return r.isEmpty() || r.get(0).get("prixMoyen") == null ? null : arrondi(((Number) r.get(0).get("prixMoyen")).doubleValue());
    }

    private Double noteMoyenne() {
        List<Document> r = executer("inscriptions", """
                { $match: { statut: "ACTIVE", moyenne: { $ne: null } } }""", """
                { $group: { _id: null, noteMoyenne: { $avg: "$moyenne" } } }""");
        return r.isEmpty() ? null : arrondi(((Number) r.get(0).get("noteMoyenne")).doubleValue());
    }

    // ---------------------------------------------------------------
    // BF-65 : Top 5 des meilleurs étudiants (moyenne générale la plus élevée)
    // Moyenne générale = moyenne des moyennes de ses formations notées (voir modèle de données).
    // ---------------------------------------------------------------
    private List<MeilleurEtudiant> top5Etudiants() {
        return executer("inscriptions", """
                { $match: { statut: "ACTIVE", moyenne: { $ne: null } } }""", """
                { $group: { _id: "$etudiantId", moyenne: { $avg: "$moyenne" }, nbFormationsNotees: { $sum: 1 } } }""", """
                { $sort: { moyenne: -1, nbFormationsNotees: -1 } }""", """
                { $limit: 5 }""", """
                { $lookup: { from: "etudiants", localField: "_id", foreignField: "_id", as: "etudiant" } }""", """
                { $unwind: "$etudiant" }""")
                .stream().map(d -> {
                    Document e = d.get("etudiant", Document.class);
                    return new MeilleurEtudiant(d.getObjectId("_id").toHexString(), e.getString("prenom"),
                            e.getString("nom"), e.getString("niveau"),
                            arrondi(((Number) d.get("moyenne")).doubleValue()), nombre(d, "nbFormationsNotees"));
                }).toList();
    }

    // ---------------------------------------------------------------
    // Inscriptions des 12 derniers mois (courbe d'évolution)
    // ---------------------------------------------------------------
    private List<InscriptionsMois> inscriptionsParMois() {
        YearMonth moisCourant = YearMonth.now(ZoneOffset.UTC);
        YearMonth premier = moisCourant.minusMonths(11);
        Date depuis = Date.from(premier.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC));

        List<Document> pipeline = List.of(
                new Document("$match", new Document("dateInscription", new Document("$gte", depuis))),
                Document.parse("""
                    { $group: { _id: { annee: { $year: "$dateInscription" }, mois: { $month: "$dateInscription" } },
                                nb: { $sum: 1 } } }"""));
        Map<YearMonth, Long> parMois = new HashMap<>();
        for (Document d : mongo.getCollection("inscriptions").aggregate(pipeline)) {
            Document id = d.get("_id", Document.class);
            parMois.put(YearMonth.of(id.getInteger("annee"), id.getInteger("mois")), nombre(d, "nb"));
        }
        // Les mois sans inscription apparaissent avec 0 (sinon la courbe aurait des trous)
        List<InscriptionsMois> resultat = new ArrayList<>();
        for (YearMonth m = premier; !m.isAfter(moisCourant); m = m.plusMonths(1)) {
            resultat.add(new InscriptionsMois(m.toString(), parMois.getOrDefault(m, 0L)));
        }
        return resultat;
    }

    /** Places occupées / places offertes, sur les formations non archivées (en %). */
    private double tauxRemplissage() {
        List<Document> r = executer("formations", """
                { $match: { statut: { $ne: "ARCHIVEE" } } }""", """
                { $group: { _id: null, occupees: { $sum: "$nbInscrits" }, offertes: { $sum: "$capaciteMax" } } }""");
        if (r.isEmpty()) return 0;
        double offertes = ((Number) r.get(0).get("offertes")).doubleValue();
        return offertes == 0 ? 0 : arrondi(100 * ((Number) r.get(0).get("occupees")).doubleValue() / offertes);
    }

    // ---------------------------------------------------------------
    // Outils
    // ---------------------------------------------------------------

    /** Exécute un pipeline dont chaque étape est écrite en JSON MongoDB. */
    private List<Document> executer(String collection, String... etapes) {
        List<Document> pipeline = new ArrayList<>();
        for (String etape : etapes) pipeline.add(Document.parse(etape));
        return mongo.getCollection(collection).aggregate(pipeline).into(new ArrayList<>());
    }

    private long compter(String collection, Document filtre) {
        return mongo.getCollection(collection).countDocuments(filtre);
    }

    private static InscriptionsFormation versInscriptionsFormation(Document d) {
        return new InscriptionsFormation(d.getObjectId("_id").toHexString(), d.getString("titre"),
                d.getString("categorie"), nombre(d, "nbInscrits"), nombre(d, "capaciteMax"));
    }

    private static long nombre(Document d, String champ) {
        return d.get(champ) instanceof Number n ? n.longValue() : 0;
    }

    private static double arrondi(double valeur) {
        return Math.round(valeur * 100) / 100.0;
    }
}
