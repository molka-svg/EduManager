// =====================================================================
//  04 - Jeu de données de test
//  20 formateurs, 100 étudiants, 30 formations, environ 200 inscriptions.
//
//  Les données sont cohérentes avec les règles du modèle :
//   - nbInscrits = nombre d'inscriptions ACTIVES, jamais plus que capaciteMax (RG-04) ;
//   - statut COMPLETE si nbInscrits = capaciteMax ;
//   - une seule inscription par couple (étudiant, formation) (RG-03) ;
//   - notes entre 0 et 20, uniquement pour les étapes déjà passées (RG-05) ;
//   - moyenne = moyenne pondérée des étapes notées, arrondie à 2 décimales (null sans note).
//  Chaque étudiant et formateur a un compte (mot de passe : Demo1234!).
//
//  Déterministe : le générateur pseudo-aléatoire part toujours de la même graine,
//  donc deux exécutions donnent les mêmes données (dates relatives au jour du lancement).
//  Sans effet si des formations existent déjà.
//
//  Lancé automatiquement au premier démarrage du conteneur (base vide).
//  Pour le lancer à la main sur une base existante (depuis le dossier codes) :
//    docker cp db/04-jeu-de-donnees.js edumanager-mongo:/tmp/04.js
//    docker exec edumanager-mongo mongosh "mongodb://molka:molka@localhost:27017/edumanager?authSource=admin" --file /tmp/04.js
//  (--file et non "<" : avec "<", mongosh lit le script ligne par ligne comme une saisie au clavier)
// =====================================================================

db = db.getSiblingDB("edumanager");

if (db.formations.countDocuments() > 0) {
  print("04 - jeu de données déjà présent : rien à faire");
} else {
  // ---------- Générateur pseudo-aléatoire à graine fixe (mulberry32) ----------
  let graine = 20262027;
  const aleatoire = () => {
    graine = (graine + 0x6d2b79f5) | 0;
    let t = Math.imul(graine ^ (graine >>> 15), 1 | graine);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
  const entre = (min, max) => min + Math.floor(aleatoire() * (max - min + 1));
  const choisir = (liste) => liste[Math.floor(aleatoire() * liste.length)];
  const melanger = (liste) => {
    const copie = liste.slice();
    for (let i = copie.length - 1; i > 0; i--) {
      const j = Math.floor(aleatoire() * (i + 1));
      [copie[i], copie[j]] = [copie[j], copie[i]];
    }
    return copie;
  };
  const arrondi2 = (x) => Math.round(x * 100) / 100;

  const HASH_DEMO = "$2b$10$/2YbylD5nWrDa.5BHsxQ7eY5CWA6QOpDfHB4oXY6GplG79ddka.lS"; // Demo1234!
  const JOUR = 24 * 3600 * 1000;
  const maintenant = new Date();
  const dansJours = (n) => new Date(maintenant.getTime() + n * JOUR);

  const PRENOMS = ["Inès", "Adam", "Sofia", "Rayan", "Chloé", "Yasmine", "Lucas", "Amira", "Hugo", "Salma",
    "Noah", "Léa", "Mehdi", "Camille", "Youssef", "Manon", "Ilyes", "Jade", "Nassim", "Emma", "Bilal", "Louise",
    "Karim", "Sarah", "Théo", "Nour", "Malik", "Zoé", "Anis", "Lina", "Omar", "Clara", "Samir", "Alice", "Walid",
    "Maya", "Hamza", "Rose", "Idris", "Eva"];
  const NOMS = ["Benali", "Martin", "Haddad", "Dubois", "Trabelsi", "Moreau", "Kaci", "Lefèvre", "Mansour", "Garcia",
    "Bernard", "Rahmani", "Petit", "Bouaziz", "Robert", "Cherif", "Richard", "Amrani", "Durand", "Belkacem",
    "Laurent", "Saidi", "Simon", "Mekki", "Michel", "Ferhat", "Fontaine", "Hamdi", "Chevalier", "Ziani"];
  const NIVEAUX = ["L1", "L2", "L3", "M1", "M2"];

  const sansAccents = (s) => s.normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase();
  const emailsPris = new Set(db.utilisateurs.find({}, { email: 1 }).toArray().map((u) => u.email));
  const emailUnique = (prenom, nom) => {
    const base = `${sansAccents(prenom)}.${sansAccents(nom)}`;
    let email = `${base}@edumanager.fr`;
    for (let n = 2; emailsPris.has(email); n++) email = `${base}${n}@edumanager.fr`;
    emailsPris.add(email);
    return email;
  };
  const comptes = [];

  // ---------- 1. Formateurs (Sarah Benali existe déjà : 19 de plus) ----------
  const SPECIALITES = ["Développement web", "Data et IA", "Cloud et DevOps", "Cybersécurité", "Design UX/UI",
    "Gestion de projet", "Bases de données"];
  const formateurs = db.formateurs.find().toArray();
  for (let i = 0; formateurs.length < 20; i++) {
    const prenom = choisir(PRENOMS), nom = choisir(NOMS);
    const f = { nom, prenom, email: emailUnique(prenom, nom), specialite: SPECIALITES[i % SPECIALITES.length],
                statut: i === 17 ? "INACTIF" : "ACTIF" };
    f._id = db.formateurs.insertOne(f).insertedId;
    formateurs.push(f);
    comptes.push({ email: f.email, motDePasse: HASH_DEMO, role: "FORMATEUR", profilId: f._id, googleId: null,
                   actif: f.statut === "ACTIF", dateCreation: maintenant });
  }

  // ---------- 2. Étudiants (Lina Martin existe déjà : 99 de plus) ----------
  const etudiants = db.etudiants.find().toArray();
  for (let i = 0; etudiants.length < 100; i++) {
    const prenom = choisir(PRENOMS), nom = choisir(NOMS);
    const e = { nom, prenom, email: emailUnique(prenom, nom), niveau: choisir(NIVEAUX),
                statut: i % 23 === 7 ? "INACTIF" : "ACTIF", dateCreation: dansJours(-entre(20, 400)) };
    e._id = db.etudiants.insertOne(e).insertedId;
    etudiants.push(e);
    comptes.push({ email: e.email, motDePasse: HASH_DEMO, role: "ETUDIANT", profilId: e._id, googleId: null,
                   actif: e.statut === "ACTIF", dateCreation: e.dateCreation });
  }
  db.utilisateurs.insertMany(comptes);

  // ---------- 3. Formations ----------
  // [titre, catégorie, spécialité du formateur, prix, durée (h)]
  const CATALOGUE = [
    ["Angular moderne : signals et standalone", "Développement web", "Développement web", 690, 35],
    ["Spring Boot : API REST sécurisées", "Développement web", "Développement web", 750, 35],
    ["JavaScript avancé", "Développement web", "Développement web", 490, 21],
    ["React et Next.js", "Développement web", "Développement web", 720, 35],
    ["Accessibilité web (RGAA)", "Développement web", "Design UX/UI", 390, 14],
    ["Python pour l'analyse de données", "Data et IA", "Data et IA", 650, 28],
    ["Machine learning appliqué", "Data et IA", "Data et IA", 990, 42],
    ["Tableaux de bord avec Power BI", "Data et IA", "Data et IA", 480, 21],
    ["IA générative en entreprise", "Data et IA", "Data et IA", 890, 21],
    ["MongoDB : modélisation et agrégations", "Bases de données", "Bases de données", 590, 28],
    ["SQL avancé et optimisation", "Bases de données", "Bases de données", 540, 21],
    ["PostgreSQL en production", "Bases de données", "Bases de données", 620, 28],
    ["Docker et Kubernetes", "Cloud et DevOps", "Cloud et DevOps", 850, 35],
    ["CI/CD avec GitHub Actions", "Cloud et DevOps", "Cloud et DevOps", 450, 14],
    ["AWS : les fondamentaux", "Cloud et DevOps", "Cloud et DevOps", 780, 28],
    ["Linux pour développeurs", "Cloud et DevOps", "Cloud et DevOps", 350, 14],
    ["Sécurité des applications web (OWASP)", "Cybersécurité", "Cybersécurité", 820, 28],
    ["Tests d'intrusion : initiation", "Cybersécurité", "Cybersécurité", 950, 35],
    ["RGPD pour les équipes techniques", "Cybersécurité", "Cybersécurité", 320, 7],
    ["Cryptographie appliquée", "Cybersécurité", "Cybersécurité", 680, 21],
    ["UX design : de la recherche au prototype", "Design", "Design UX/UI", 590, 28],
    ["Figma avancé et design systems", "Design", "Design UX/UI", 520, 21],
    ["Design d'interfaces mobiles", "Design", "Design UX/UI", 560, 21],
    ["Scrum et méthodes agiles", "Gestion de projet", "Gestion de projet", 420, 14],
    ["Piloter un projet numérique", "Gestion de projet", "Gestion de projet", 580, 21],
    ["Product owner : prioriser la valeur", "Gestion de projet", "Gestion de projet", 640, 21],
    ["Git et le travail en équipe", "Développement web", "Développement web", 290, 7],
    ["Architecture microservices", "Cloud et DevOps", "Développement web", 920, 35],
    ["Data engineering avec Spark", "Data et IA", "Data et IA", 970, 35],
    ["Initiation à la programmation", "Développement web", "Développement web", 250, 21],
  ];
  const ETAPES = [
    [{ code: "TP", libelle: "Travaux pratiques", coefficient: 1, ordre: 1 },
     { code: "PROJET", libelle: "Projet", coefficient: 2, ordre: 2 },
     { code: "EXAMEN", libelle: "Examen final", coefficient: 2, ordre: 3 }],
    [{ code: "QCM", libelle: "QCM", coefficient: 1, ordre: 1 },
     { code: "EXAMEN", libelle: "Examen final", coefficient: 3, ordre: 2 }],
    [{ code: "DEVOIR", libelle: "Devoir maison", coefficient: 1, ordre: 1 },
     { code: "TP", libelle: "Travaux pratiques", coefficient: 1, ordre: 2 },
     { code: "SOUTENANCE", libelle: "Soutenance", coefficient: 2, ordre: 3 }],
  ];

  const formateursActifs = formateurs.filter((f) => f.statut === "ACTIF");
  const formations = CATALOGUE.map(([titre, categorie, specialite, prix, duree], i) => {
    const candidats = formateursActifs.filter((f) => f.specialite === specialite);
    const formateur = candidats.length ? choisir(candidats) : choisir(formateursActifs);
    // Début réparti de -240 à +150 jours : formations terminées, en cours et à venir
    const debut = dansJours(-240 + Math.round((i * 390) / CATALOGUE.length) + entre(-6, 6));
    const fin = new Date(debut.getTime() + Math.max(2, Math.ceil(duree / 7)) * 7 * JOUR);
    return {
      titre, categorie, prix, duree,
      description: `${titre} : formation de ${duree} heures, alternant apports théoriques et mises en pratique encadrées.`,
      capaciteMax: choisir([10, 12, 15, 15, 20, 20, 25]),
      nbInscrits: 0,
      formateurId: formateur._id,
      dateDebut: debut,
      dateFin: fin,
      statut: "OUVERTE",
      etapes: ETAPES[i % ETAPES.length],
    };
  });
  // Deux anciennes formations archivées
  formations[0].statut = "ARCHIVEE";
  formations[3].statut = "ARCHIVEE";
  const idsFormations = db.formations.insertMany(formations).insertedIds;
  formations.forEach((f, i) => { f._id = idsFormations[i]; });

  // ---------- 4. Inscriptions ----------
  const etudiantsActifs = etudiants.filter((e) => e.statut === "ACTIF");
  const lina = etudiants.find((e) => e.email === "etudiant@edumanager.fr");
  const inscriptions = [];

  formations.forEach((f, i) => {
    // Taux de remplissage varié (environ 1/3 en moyenne) ; quelques formations pleines
    const taux = i % 7 === 2 ? 1 : 0.15 + aleatoire() * 0.35;
    const nombre = Math.min(f.capaciteMax, Math.round(f.capaciteMax * taux));
    const inscrits = melanger(etudiantsActifs).slice(0, nombre);
    // Lina (compte de démonstration) suit quelques formations
    if (lina && [9, 1, 21].includes(i) && !inscrits.includes(lina) && inscrits.length < f.capaciteMax) inscrits.push(lina);

    const termine = f.dateFin < maintenant;
    const commence = f.dateDebut < maintenant;
    inscrits.forEach((e) => {
      // Étapes notées : toutes si la formation est terminée, la première si elle est en cours
      const etapesNotees = termine ? f.etapes : commence ? f.etapes.slice(0, 1) : [];
      const niveauEtudiant = 8 + aleatoire() * 9;          // chaque étudiant a son "niveau" moyen
      const notes = etapesNotees.map((et) => ({
        etape: et.code,
        valeur: Math.max(0, Math.min(20, Math.round((niveauEtudiant + (aleatoire() - 0.5) * 6) * 2) / 2)),
      }));
      const totalCoef = etapesNotees.reduce((s, et) => s + et.coefficient, 0);
      const moyenne = notes.length
        ? arrondi2(notes.reduce((s, n, k) => s + n.valeur * etapesNotees[k].coefficient, 0) / totalCoef)
        : null;
      inscriptions.push({
        etudiantId: e._id, formationId: f._id,
        // Inscription 1 à 3 mois avant le début, jamais dans le futur
        dateInscription: new Date(Math.min(f.dateDebut.getTime() - entre(10, 90) * JOUR,
                                            maintenant.getTime() - entre(0, 25) * JOUR)),
        statut: "ACTIVE", notes, moyenne,
      });
    });
    f.nbInscrits = inscrits.length;
  });

  // Quelques inscriptions annulées (sur des formations où l'étudiant n'est pas déjà inscrit)
  const dejaInscrit = new Set(inscriptions.map((x) => `${x.etudiantId}-${x.formationId}`));
  for (let k = 0; k < 15; k++) {
    const f = choisir(formations), e = choisir(etudiantsActifs);
    const cle = `${e._id}-${f._id}`;
    if (dejaInscrit.has(cle)) continue;
    dejaInscrit.add(cle);
    inscriptions.push({ etudiantId: e._id, formationId: f._id, dateInscription: dansJours(-entre(10, 200)),
                        statut: "ANNULEE", notes: [], moyenne: null });
  }
  db.inscriptions.insertMany(inscriptions);

  // ---------- 5. Champs calculés des formations ----------
  formations.forEach((f) => {
    const statut = f.statut === "ARCHIVEE" ? "ARCHIVEE" : f.nbInscrits >= f.capaciteMax ? "COMPLETE" : "OUVERTE";
    db.formations.updateOne({ _id: f._id }, { $set: { nbInscrits: f.nbInscrits, statut } });
  });

  print(`04 - jeu de données créé : ${db.formateurs.countDocuments()} formateurs, ${db.etudiants.countDocuments()} étudiants, `
      + `${db.formations.countDocuments()} formations, ${db.inscriptions.countDocuments()} inscriptions `
      + `(${db.inscriptions.countDocuments({ statut: "ACTIVE" })} actives)`);
}
