# EduManager

Plateforme web de gestion des formations d'une école : étudiants, formateurs, formations, inscriptions et notes.

Projet Master 1 : Angular + Spring Boot + MongoDB.

## Prérequis

| Outil | Version |
|---|---|
| Java (JDK) | 21 |
| Node.js | 22 ou plus |
| Angular CLI | 21 (`npm install -g @angular/cli`) |
| Docker Desktop | récent |
| MongoDB Compass | facultatif, pour visualiser la base |

Maven n'est pas nécessaire : le backend contient le wrapper `mvnw`.

## Lancement

### 1. Base de données (MongoDB dans Docker)

```bash
docker compose up -d
```

Au **premier** démarrage, les scripts du dossier `db/` sont exécutés dans l'ordre :

| Script | Rôle |
|---|---|
| `01-collections-validation.js` | crée les 5 collections et leurs règles `$jsonSchema` |
| `02-index.js` | crée les index (uniques, composés, partiels) |
| `03-comptes-demo.js` | insère les comptes de démonstration |

Pour repartir d'une base vide et rejouer les scripts : `docker compose down -v` puis `docker compose up -d`.

Connexion avec Compass : `mongodb://molka:molka@localhost:27017/?authSource=admin`

### 2. Backend (Spring Boot, port 8080)

```bash
cd backend
./mvnw spring-boot:run        # Windows : mvnw.cmd spring-boot:run
```

### 3. Frontend (Angular, port 4200)

```bash
cd frontend
npm install
npm start
```

Ouvrir http://localhost:4200

## Comptes de démonstration

Mot de passe commun : **Demo1234!**

| Rôle | E-mail |
|---|---|
| Administrateur | admin@edumanager.fr |
| Formateur | formateur@edumanager.fr |
| Étudiant | etudiant@edumanager.fr |

## Organisation Git

- `main` : versions stables livrées
- `develop` : intégration du travail de l'équipe
- `feature/...` : une branche par tâche, fusionnée dans `develop` par Pull Request
