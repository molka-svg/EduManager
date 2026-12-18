# EduManager

Plateforme web de gestion des formations d'une école : étudiants, formateurs, formations, inscriptions et notes.

Projet Master 1 : Angular + Spring Boot + MongoDB.

## Prérequis

| Outil | Version |
|---|---|
| Docker Desktop | récent (suffit pour lancer toute l'application) |
| Java (JDK) | 21 (développement du backend) |
| Node.js | 22 ou plus (développement du frontend) |
| Angular CLI | 21 (`npm install -g @angular/cli`) |
| MongoDB Compass | facultatif, pour visualiser la base |

Maven n'est pas nécessaire : le backend contient le wrapper `mvnw`.

## Lancement rapide : tout dans Docker

```bash
docker compose up -d --build
```

Trois conteneurs démarrent : `edumanager-mongo` (base), `edumanager-backend` (API, port 8080) et
`edumanager-frontend` (nginx, port 4200). Le backend attend que la base soit prête.

Ouvrir http://localhost:4200

| Commande | Effet |
|---|---|
| `docker compose ps` | état des conteneurs |
| `docker compose logs -f backend` | journaux du backend |
| `docker compose down` | arrêter (les données sont conservées) |
| `docker compose down -v` | arrêter et effacer la base (les scripts de `db/` seront rejoués) |

En production, définir `JWT_SECRET` (et les identifiants MongoDB) dans un fichier `.env` : voir `.env.example`.

## Lancement en développement

### 1. Base de données (MongoDB dans Docker)

```bash
docker compose up -d mongo
```

Au **premier** démarrage, les scripts du dossier `db/` sont exécutés dans l'ordre :

| Script | Rôle |
|---|---|
| `01-collections-validation.js` | crée les 5 collections et leurs règles `$jsonSchema` |
| `02-index.js` | crée les index (uniques, composés, partiels) |
| `03-comptes-demo.js` | insère les comptes de démonstration |
| `04-jeu-de-donnees.js` | insère un jeu de données réaliste (étudiants, formateurs, formations, inscriptions, notes) |

Pour repartir d'une base vide et rejouer les scripts : `docker compose down -v` puis `docker compose up -d mongo`.

Connexion avec Compass : `mongodb://molka:molka@localhost:27017/?authSource=admin`

### 2. Backend (Spring Boot, port 8080)

```bash
cd backend
./mvnw spring-boot:run        # Windows : mvnw.cmd spring-boot:run
./mvnw test                   # tests
```

Si le conteneur `edumanager-backend` tourne déjà, l'arrêter d'abord (`docker compose stop backend`) : le port 8080 serait occupé.

### 3. Frontend (Angular, port 4200)

```bash
cd frontend
npm install
npm start
```

Ouvrir http://localhost:4200 (arrêter d'abord `edumanager-frontend` s'il tourne : `docker compose stop frontend`).

## Comptes de démonstration

Mot de passe commun : **Demo1234!**

| Rôle | E-mail |
|---|---|
| Administrateur | admin@edumanager.fr |
| Formateur | formateur@edumanager.fr |
| Étudiant | etudiant@edumanager.fr |

## Fonctionnalités

**Administrateur**
- Tableau de bord : indicateurs clés, Top 5 des formations et des étudiants, formations par catégorie, inscriptions par mois, prochaines formations, dernières inscriptions
- Gestion des formations : création, modification (étapes d'évaluation et coefficients, moyennes recalculées), fiche détaillée avec les inscrits et la moyenne, archivage, suppression contrôlée (refusée si la formation a des inscriptions : l'archivage est proposé)
- Gestion des étudiants, des formateurs, des inscriptions et des comptes
- Export CSV des listes d'étudiants et d'inscriptions (filtres appliqués, compatible Excel)
- Relevé de notes PDF de chaque étudiant
- Statistiques détaillées

**Formateur** : ses formations, ses étudiants, saisie des notes par étape.

**Étudiant** : catalogue, inscriptions, notes, et téléchargement de son relevé de notes en PDF.

## Organisation Git

- `main` : versions stables livrées
- `develop` : intégration du travail de l'équipe
- `feature/...` : une branche par tâche, fusionnée dans `develop` par Pull Request
