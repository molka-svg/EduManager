
# EduManager — Espace Formateur

## 1. Présentation

**Réalisé par : Abir CHARAKA**  
**Formation : Master 1**  
**Année universitaire : 2026-2027**  
**Branche Git : feature/formateur**

L'espace Formateur permet aux formateurs de consulter leurs formations, de suivre les étudiants inscrits, de gérer leurs évaluations et de visualiser leurs statistiques.

## 2. Technologies utilisées

- Frontend : Angular, TypeScript, HTML et SCSS.
- Backend : Java et Spring Boot.
- Base de données : MongoDB.
- Authentification : JWT et Spring Security.
- Environnement : Docker.
- Gestion de versions : Git et GitHub.

## 3. Fonctionnalités développées

### 3.1. Tableau de bord

Le tableau de bord présente les indicateurs du formateur :

- Nombre de formations attribuées.
- Nombre d'étudiants distincts.
- Nombre d'inscriptions actives.
- Moyenne globale des inscriptions évaluées.
- Moyennes par formation.
- Répartition des étudiants par formation.
- Accès rapide aux différentes fonctionnalités.

![Tableau de bord](captures/tableau-de-bord.png)

### 3.2. Mes formations

Le formateur peut consulter uniquement les formations qui lui sont attribuées.

Les informations affichées comprennent :

- Le titre et la description.
- La catégorie.
- La durée.
- Le nombre d'inscrits.
- La capacité maximale.
- Le statut de la formation.
- Les étapes d'évaluation.

![Mes formations](captures/mes-formations.png)

### 3.3. Étudiants inscrits

Cette interface permet au formateur de consulter les étudiants inscrits à ses formations.

Elle propose :

- La liste des étudiants.
- Les informations des étudiants.
- La recherche par nom.
- Le filtrage par formation.
- La consultation des moyennes.

![Étudiants inscrits](captures/etudiants-inscrits.png)

### 3.4. Saisie et modification des notes

Le formateur peut sélectionner une formation, consulter les évaluations des étudiants et saisir ou modifier leurs notes.

Les règles appliquées sont :

- Une note doit être comprise entre 0 et 20.
- Une seule note est autorisée par étape et par inscription.
- Seules les inscriptions actives peuvent être notées.
- Le formateur peut modifier uniquement les notes des étudiants de ses formations.
- Les notes et la moyenne sont enregistrées dans MongoDB.

![Saisie des notes](captures/saisie-notes.png)

### 3.5. Calcul automatique des moyennes

La moyenne est calculée selon les coefficients des étapes déjà évaluées.

Formule :

Moyenne = Somme des (notes × coefficients) / Somme des coefficients

Exemple :

| Évaluation | Note | Coefficient |
|------------|------|-------------|
| Devoir maison | 14 | 1 |
| Travaux pratiques | 16 | 1 |
| Soutenance | 18 | 2 |

Moyenne = (14 + 16 + 18 × 2) / 4

Résultat : 16,50/20.

La moyenne est arrondie à deux décimales et recalculée automatiquement après chaque modification.

## 4. Architecture technique

L'espace Formateur repose sur une architecture client-serveur.

Angular → API REST Spring Boot → MongoDB

Le frontend communique avec le backend grâce à des requêtes HTTP sécurisées par un jeton JWT.

Le backend vérifie les autorisations, applique les règles métier et communique avec MongoDB.

## 5. API REST développées

| Méthode | Endpoint | Description |
|---------|----------|-------------|
| GET | /api/formateur/formations | Consulter ses formations |
| GET | /api/formateur/etudiants | Consulter les étudiants inscrits |
| GET | /api/formateur/formations/{formationId}/notes | Consulter les notes |
| PATCH | /api/formateur/inscriptions/{inscriptionId}/notes | Ajouter ou modifier une note |

## 6. Collections MongoDB utilisées

### utilisateurs

Identification du compte connecté et vérification du rôle FORMATEUR.

### formations

Informations des formations, formateur responsable et étapes d'évaluation avec coefficients.

### etudiants

Informations des étudiants inscrits.

### inscriptions

Relations entre les étudiants et les formations, notes et moyennes calculées.

Les opérations utilisent notamment les agrégations MongoDB avec les étapes $match, $lookup, $unwind et $sort.

## 7. Sécurité

La sécurité repose sur :

- L'authentification JWT.
- La vérification du rôle FORMATEUR.
- L'identification du formateur connecté.
- La vérification de l'appartenance des formations.
- La validation des notes.
- La protection contre les accès non autorisés.
- La mise à jour atomique des notes et de la moyenne.

## 8. Tests réalisés

### Tests fonctionnels

| Test | Résultat |
|------|----------|
| Affichage du tableau de bord | Réussi |
| Consultation des formations | Réussi |
| Affichage des étudiants inscrits | Réussi |
| Consultation des notes | Réussi |
| Modification d'une note | Réussi |

### Tests de sécurité

| Test | Résultat |
|------|----------|
| Accès sans authentification | HTTP 401 |
| Accès avec le rôle étudiant | HTTP 403 |
| Connexion avec le rôle formateur | Autorisée |
| Consultation de ses formations | Autorisée |
| Consultation des notes d'un autre formateur | HTTP 404 |
| Modification des notes d'un autre formateur | HTTP 404 |

Les tests de sécurité ont été réalisés avec PowerShell et les API REST le 17 décembre 2026.

## 9. Historique des commits

| Commit | Description |
|--------|-------------|
| c17b4f6 | Ajout API des formations du formateur |
| c6e90f7 | Ajout interface Mes formations du formateur |
| 3c5720c | Ajout gestion des étudiants inscrits du formateur |
| 1edbab9 | Ajout saisie des notes et calcul automatique des moyennes |
| 6328624 | Ajout tableau de bord et statistiques du formateur |

## 10. Conclusion

L'espace Formateur permet de centraliser la gestion pédagogique des formations, des étudiants et des évaluations.

Les fonctionnalités développées facilitent le suivi des résultats et garantissent, grâce aux contrôles d'autorisation, la protection des données des étudiants.

**Développé par Abir CHARAKA — Projet EduManager.**
