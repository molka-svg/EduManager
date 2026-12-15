// =====================================================================
//  03 - Comptes de démonstration (un par rôle)
//  Mot de passe de démonstration pour les trois comptes : Demo1234!
//  Il est stocké uniquement sous forme de hachage BCrypt (coût 10).
// =====================================================================

db = db.getSiblingDB("edumanager");

const HASH_DEMO = "$2b$10$/2YbylD5nWrDa.5BHsxQ7eY5CWA6QOpDfHB4oXY6GplG79ddka.lS";
const maintenant = new Date();

// ---- 1. Les profils métier
const formateurId = db.formateurs.insertOne({
  nom: "Benali",
  prenom: "Sarah",
  email: "formateur@edumanager.fr",
  specialite: "Développement web",
  statut: "ACTIF"
}).insertedId;

const etudiantId = db.etudiants.insertOne({
  nom: "Martin",
  prenom: "Lina",
  email: "etudiant@edumanager.fr",
  niveau: "M1",
  statut: "ACTIF",
  dateCreation: maintenant
}).insertedId;

// ---- 2. Les comptes de connexion, reliés aux profils par profilId
db.utilisateurs.insertMany([
  { email: "admin@edumanager.fr",     motDePasse: HASH_DEMO, role: "ADMIN",     profilId: null,        googleId: null, actif: true, dateCreation: maintenant },
  { email: "formateur@edumanager.fr", motDePasse: HASH_DEMO, role: "FORMATEUR", profilId: formateurId, googleId: null, actif: true, dateCreation: maintenant },
  { email: "etudiant@edumanager.fr",  motDePasse: HASH_DEMO, role: "ETUDIANT",  profilId: etudiantId,  googleId: null, actif: true, dateCreation: maintenant }
]);

print("03 - comptes de démonstration créés (mot de passe : Demo1234!)");
