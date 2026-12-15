// =====================================================================
//  02 - Création des index
//  Exécuté automatiquement par Docker après 01-collections-validation.js
// =====================================================================

db = db.getSiblingDB("edumanager");

// ---- Index uniques : garantissent les règles d'unicité au niveau de la base
db.etudiants.createIndex({ email: 1 }, { unique: true, name: "uk_etudiants_email" });        // RG-01
db.formateurs.createIndex({ email: 1 }, { unique: true, name: "uk_formateurs_email" });      // RG-02
db.utilisateurs.createIndex({ email: 1 }, { unique: true, name: "uk_utilisateurs_email" });  // connexion

// Index composé unique : interdit qu'un étudiant s'inscrive deux fois à la même formation (RG-03)
// et accélère la recherche des inscriptions d'un étudiant (préfixe etudiantId)
db.inscriptions.createIndex({ etudiantId: 1, formationId: 1 }, { unique: true, name: "uk_inscriptions_etudiant_formation" });

// ---- Index uniques partiels : seuls les documents où le champ est renseigné sont indexés
// (les administrateurs n'ont pas de profil, la plupart des comptes n'ont pas de googleId)
db.utilisateurs.createIndex({ profilId: 1 }, {
  unique: true, name: "uk_utilisateurs_profil",
  partialFilterExpression: { profilId: { $type: "objectId" } }
});
db.utilisateurs.createIndex({ googleId: 1 }, {
  unique: true, name: "uk_utilisateurs_google",
  partialFilterExpression: { googleId: { $type: "string" } }
});

// ---- Index de recherche
db.inscriptions.createIndex({ formationId: 1, statut: 1 }, { name: "idx_inscriptions_formation_statut" }); // étudiants d'une formation
db.formations.createIndex({ categorie: 1, prix: 1 }, { name: "idx_formations_categorie_prix" });           // filtres du catalogue
db.formations.createIndex({ formateurId: 1 }, { name: "idx_formations_formateur" });                       // formations d'un formateur
db.etudiants.createIndex({ niveau: 1, statut: 1 }, { name: "idx_etudiants_niveau_statut" });                // filtre des étudiants

print("02 - index créés");
