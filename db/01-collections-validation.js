// =====================================================================
//  01 - Création des collections et règles de validation ($jsonSchema)
//  Exécuté automatiquement par Docker au premier démarrage de MongoDB.
//  Exécution manuelle : mongosh "mongodb://molka:molka@localhost:27017/edumanager?authSource=admin" db/01-collections-validation.js
// =====================================================================

db = db.getSiblingDB("edumanager");

// ---------------------------------------------------------------------
// utilisateurs : comptes de connexion (un par personne)
// ---------------------------------------------------------------------
db.createCollection("utilisateurs", {
  validator: {
    $jsonSchema: {
      bsonType: "object",
      required: ["email", "role", "actif", "dateCreation"],
      properties: {
        email:        { bsonType: "string", pattern: "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$",
                        description: "e-mail obligatoire et valide" },
        motDePasse:   { bsonType: "string", description: "hachage BCrypt (absent pour un compte uniquement Google)" },
        role:         { enum: ["ADMIN", "FORMATEUR", "ETUDIANT"], description: "rôle obligatoire" },
        profilId:     { bsonType: ["objectId", "null"], description: "référence vers etudiants ou formateurs" },
        googleId:     { bsonType: ["string", "null"] },
        actif:        { bsonType: "bool" },
        dateCreation: { bsonType: "date" }
      }
    }
  }
});

// ---------------------------------------------------------------------
// etudiants : profils des étudiants
// ---------------------------------------------------------------------
db.createCollection("etudiants", {
  validator: {
    $jsonSchema: {
      bsonType: "object",
      required: ["nom", "prenom", "email", "niveau", "statut", "dateCreation"],
      properties: {
        nom:          { bsonType: "string", minLength: 1 },
        prenom:       { bsonType: "string", minLength: 1 },
        email:        { bsonType: "string", pattern: "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$" },
        niveau:       { enum: ["L1", "L2", "L3", "M1", "M2"] },
        statut:       { enum: ["ACTIF", "INACTIF"] },
        dateCreation: { bsonType: "date" }
      }
    }
  }
});

// ---------------------------------------------------------------------
// formateurs : profils des formateurs
// ---------------------------------------------------------------------
db.createCollection("formateurs", {
  validator: {
    $jsonSchema: {
      bsonType: "object",
      required: ["nom", "prenom", "email", "specialite", "statut"],
      properties: {
        nom:        { bsonType: "string", minLength: 1 },
        prenom:     { bsonType: "string", minLength: 1 },
        email:      { bsonType: "string", pattern: "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$" },
        specialite: { bsonType: "string", minLength: 1 },
        statut:     { enum: ["ACTIF", "INACTIF"] }
      }
    }
  }
});

// ---------------------------------------------------------------------
// formations : catalogue, avec les étapes d'évaluation imbriquées
// ---------------------------------------------------------------------
db.createCollection("formations", {
  validator: {
    $jsonSchema: {
      bsonType: "object",
      required: ["titre", "description", "categorie", "prix", "duree", "capaciteMax",
                 "nbInscrits", "formateurId", "dateDebut", "dateFin", "statut", "etapes"],
      properties: {
        titre:       { bsonType: "string", minLength: 1 },
        description: { bsonType: "string" },
        categorie:   { bsonType: "string", minLength: 1 },
        prix:        { bsonType: "number", minimum: 0 },
        duree:       { bsonType: "number", minimum: 1, description: "en heures" },
        capaciteMax: { bsonType: "number", minimum: 1 },
        nbInscrits:  { bsonType: "number", minimum: 0 },
        formateurId: { bsonType: "objectId", description: "référence vers formateurs" },
        dateDebut:   { bsonType: "date" },
        dateFin:     { bsonType: "date" },
        statut:      { enum: ["OUVERTE", "COMPLETE", "ARCHIVEE"] },
        etapes: {
          bsonType: "array",
          minItems: 1,
          items: {
            bsonType: "object",
            required: ["code", "libelle", "coefficient", "ordre"],
            properties: {
              code:        { bsonType: "string", minLength: 1 },
              libelle:     { bsonType: "string", minLength: 1 },
              coefficient: { bsonType: "number", minimum: 1 },
              ordre:       { bsonType: "number", minimum: 1 }
            }
          }
        }
      }
    },
    // Règles qui comparent deux champs (impossible en $jsonSchema seul)
    $expr: {
      $and: [
        { $lte: ["$nbInscrits", "$capaciteMax"] },   // RG-04 : jamais plus d'inscrits que de places
        { $gte: ["$dateFin", "$dateDebut"] }          // la fin ne précède pas le début
      ]
    }
  }
});

// ---------------------------------------------------------------------
// inscriptions : lien étudiant <-> formation, avec les notes imbriquées
// ---------------------------------------------------------------------
db.createCollection("inscriptions", {
  validator: {
    $jsonSchema: {
      bsonType: "object",
      required: ["etudiantId", "formationId", "dateInscription", "statut"],
      properties: {
        etudiantId:      { bsonType: "objectId", description: "référence vers etudiants" },
        formationId:     { bsonType: "objectId", description: "référence vers formations" },
        dateInscription: { bsonType: "date" },
        statut:          { enum: ["ACTIVE", "ANNULEE"] },
        notes: {
          bsonType: "array",
          items: {
            bsonType: "object",
            required: ["etape", "valeur"],
            properties: {
              etape:  { bsonType: "string", description: "code d'une étape de la formation" },
              valeur: { bsonType: "number", minimum: 0, maximum: 20, description: "RG-05 : note entre 0 et 20" }
            }
          }
        },
        moyenne: { bsonType: ["number", "null"], minimum: 0, maximum: 20 }
      }
    }
  }
});

print("01 - collections créées : " + db.getCollectionNames().sort().join(", "));
