# Espace étudiant

Partie du projet EduManager réalisée par **Marietou** : tout ce que voit et fait un étudiant connecté.

- Branche : `feature/espace-etudiant`
- Pull Request : [#10](https://github.com/molka-svg/EduManager/pull/10)

## Sommaire

1. [Fonctionnalités](#fonctionnalités)
2. [Captures d'écran](#captures-décran)
3. [Tester en local](#tester-en-local)
4. [API REST](#api-rest)
5. [Règles de gestion et sécurité](#règles-de-gestion-et-sécurité)
6. [Requêtes MongoDB utilisées](#requêtes-mongodb-utilisées)
7. [Fichiers ajoutés](#fichiers-ajoutés)

## Fonctionnalités

| Page | Ce que fait l'étudiant | Besoins couverts |
|---|---|---|
| Tableau de bord | Voit sa moyenne générale, ses formations en cours, à venir et validées, ses prochaines formations | BF-66 |
| Catalogue | Cherche une formation par mot-clé, filtre par catégorie, prix, période et places disponibles, trie les résultats, change de page | BF-30, BF-34 à BF-37 |
| Détail d'une formation | Voit les dates, la durée, le formateur, les étapes d'évaluation et leurs coefficients, les places restantes | BF-30 |
| Inscription | S'inscrit en un clic, après une fenêtre de confirmation | BF-40 à BF-42 |
| Annulation | Annule son inscription tant que la formation n'a pas commencé | BF-43 |
| Mes inscriptions | Suit ses inscriptions par onglet : toutes, à venir, en cours, terminées, annulées | BF-47 |
| Mes notes | Voit ses notes étape par étape, la moyenne de chaque formation et sa moyenne générale | BF-54 |

## Captures d'écran

Captures prises avec le compte de démonstration `etudiant@edumanager.fr` (Lina Martin) et le jeu de données du dossier `db/`.

### Tableau de bord

Le bandeau reprend celui de l'accueil administrateur, avec le prénom de l'étudiant connecté.

![Tableau de bord étudiant](captures/01-tableau-de-bord.png)

### Catalogue

Chaque carte affiche la catégorie, le prix, le formateur, les dates, la durée et les places restantes. Le bouton devient « Complète » quand la formation n'a plus de place, et « Déjà inscrit(e) » quand l'étudiant y est déjà inscrit.

![Catalogue des formations](captures/02-catalogue.png)

### Confirmation d'inscription

![Fenêtre de confirmation d'inscription](captures/03-confirmation-inscription.png)

### Détail d'une formation

![Détail d'une formation](captures/04-detail-formation.png)

### Mes inscriptions

Le bouton « Annuler » n'apparaît que pour les formations qui n'ont pas encore commencé.

![Mes inscriptions](captures/05-mes-inscriptions.png)

### Confirmation d'annulation

![Fenêtre de confirmation d'annulation](captures/06-confirmation-annulation.png)

### Mes notes

Moyenne d'une formation = Σ (note × coefficient) / Σ coefficients. Une formation est validée quand toutes ses étapes sont notées et que sa moyenne atteint 10/20.

![Mes notes](captures/07-mes-notes.png)

### Version mobile

<img src="captures/08-catalogue-mobile.png" alt="Catalogue sur mobile" width="300">

## Tester en local

Lancer le projet comme indiqué dans le [README principal](../../README.md) (MongoDB avec Docker, backend, frontend), puis :

1. ouvrir http://localhost:4200 ;
2. cliquer sur le bouton **Étudiant** de la page de connexion, ou saisir `etudiant@edumanager.fr` / `Demo1234!` ;
3. parcourir le menu : Tableau de bord, Catalogue, Mes inscriptions, Mes notes.

Scénarios à essayer :

| Action | Résultat attendu |
|---|---|
| S'inscrire à une formation ouverte | Message « Inscription enregistrée », une place de moins |
| Ouvrir une formation où l'on est déjà inscrit | Bouton « Déjà inscrit(e) » |
| Ouvrir une formation complète | Bouton « Complète », désactivé |
| Annuler une inscription à venir | La place est libérée, l'inscription passe dans l'onglet « Annulées » |
| Se réinscrire après une annulation | L'inscription est réactivée |
| Ouvrir `/etudiant` avec le compte administrateur | Accès refusé |

## API REST

Toutes les routes sont sous `/api/etudiant` et réservées au rôle `ETUDIANT` (jeton JWT obligatoire).

| Méthode | Route | Rôle |
|---|---|---|
| GET | `/tableau-de-bord` | Indicateurs du tableau de bord |
| GET | `/formations` | Catalogue paginé |
| GET | `/formations/categories` | Liste des catégories pour le filtre |
| GET | `/formations/{id}` | Détail d'une formation |
| GET | `/inscriptions` | Inscriptions de l'étudiant connecté |
| POST | `/inscriptions` | Inscription : corps `{ "formationId": "..." }` |
| PATCH | `/inscriptions/{id}/annulation` | Annulation d'une inscription |
| GET | `/notes` | Notes, moyennes par formation et moyenne générale |

Paramètres de `GET /formations` :

| Paramètre | Valeur par défaut | Rôle |
|---|---|---|
| `recherche` | — | Mot-clé cherché dans le titre, la description et la catégorie |
| `categorie` | — | Catégorie exacte |
| `prixMin`, `prixMax` | — | Intervalle de prix |
| `aVenir` | `false` | Seulement les formations qui n'ont pas commencé |
| `disponibles` | `false` | Seulement les formations avec des places libres |
| `tri` | `date` | `date`, `prix`, `prix-desc`, `titre` ou `inscrits` |
| `page`, `taille` | `0`, `9` | Pagination |

Codes de réponse :

| Code | Cas |
|---|---|
| 201 | Inscription créée |
| 400 | Paramètre invalide (tri inconnu, prix minimum supérieur au prix maximum, corps vide) |
| 401 | Pas de jeton |
| 403 | Jeton d'un autre rôle (administrateur, formateur) |
| 404 | Formation ou inscription introuvable, ou inscription d'un autre étudiant |
| 409 | Déjà inscrit, formation complète, formation commencée, annulation impossible |

## Règles de gestion et sécurité

| Règle | Comment elle est appliquée |
|---|---|
| RG-03 : pas de double inscription | Index unique composé `{ etudiantId, formationId }` (`db/02-index.js`) et contrôle dans `InscriptionService` |
| RG-04 : capacité maximale | Réservation atomique de la place (`updateOne` conditionnel) avant l'insertion |
| RG-06 : un étudiant ne voit que ses données | L'identité vient du jeton JWT, jamais de l'URL ; une inscription d'un autre étudiant renvoie 404 |
| RG-10 : annulation avant le début | Date de début vérifiée côté serveur (409 sinon) |
| Données vérifiées | Paramètres validés côté serveur ; la recherche échappe les caractères spéciaux (`Pattern.quote`) pour éviter l'injection d'expressions régulières |
| Protection XSS | Angular échappe automatiquement tout texte affiché avec `{{ }}` (équivalent de `htmlspecialchars()`) |

L'inscription et l'annulation réutilisent le service `InscriptionService` existant : les règles sont écrites une seule fois pour l'espace administrateur et l'espace étudiant.

## Requêtes MongoDB utilisées

- **Catalogue** : `find()` avec `$and`, `$or`, `$regex` (titre, description, catégorie), `$gte`, `$lte`, `$gt`, tri (`sort`), pagination (`skip`, `limit`) et comptage du total.
- **Catégories** : `distinct()`.
- **Mes inscriptions, mes notes, tableau de bord** : pipelines d'agrégation avec `$match`, `$lookup` (inscriptions → formations → formateurs), `$unwind` et `$sort`.
- **Inscription et annulation** (via `InscriptionService`) : `updateOne` avec `$expr: { $lt: ["$nbInscrits", "$capaciteMax"] }` et `$inc` sur `nbInscrits`, pour réserver une place sans jamais dépasser la capacité, ou la libérer.

## Fichiers ajoutés

Backend, dans `backend/src/main/java/edumanager/backend/` :

| Fichier | Rôle |
|---|---|
| `controller/EspaceEtudiantController.java` | Routes `/api/etudiant` |
| `service/EspaceEtudiantService.java` | Requêtes MongoDB, calcul des moyennes |
| `dto/espaceetudiant/*.java` | Objets renvoyés au frontend |

Frontend, dans `frontend/src/app/` :

| Fichier | Rôle |
|---|---|
| `core/etudiant/espace-etudiant.models.ts` | Types TypeScript des réponses |
| `core/etudiant/espace-etudiant.service.ts` | Appels HTTP à l'API |
| `pages/etudiant/tableau-de-bord/` | Tableau de bord |
| `pages/etudiant/catalogue/` | Catalogue |
| `pages/etudiant/formation/` | Détail d'une formation |
| `pages/etudiant/inscriptions/` | Mes inscriptions |
| `pages/etudiant/notes/` | Mes notes |
| `pages/etudiant/fenetre-inscription.ts`, `fenetre-annulation.ts` | Fenêtres de confirmation |
| `pages/etudiant/_etudiant.scss` | Styles communs de l'espace étudiant |

Fichier existant modifié : `app.routes.ts`, uniquement pour **ajouter** les routes de l'espace étudiant.
