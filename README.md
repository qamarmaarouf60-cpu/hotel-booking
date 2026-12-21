# Smart-Booking

## Présentation du projet

Smart-Booking est un projet académique qui combine le Machine Learning, le développement backend et le développement mobile pour proposer une solution intelligente de gestion des réservations hôtelières.

Le projet permet de gérer les hôtels, les chambres, les clients et les réservations, tout en utilisant des modèles de Machine Learning pour prédire le risque d'annulation d'une réservation.

La prédiction repose sur les informations de réservation, les caractéristiques des clients et les données météorologiques.

## 1. Objectifs du projet

- Analyser les facteurs qui influencent les annulations des réservations hôtelières.
- Intégrer les données météorologiques aux données de réservation.
- Nettoyer et préparer les données pour le Machine Learning.
- Entraîner et comparer plusieurs algorithmes de classification.
- Prédire la probabilité d'annulation d'une réservation.
- Intégrer les modèles entraînés dans une API REST.
- Proposer une application Android destinée aux clients et aux managers.
- Vérifier le fonctionnement du système à travers des tests automatisés.

## 2. Fonctionnalités

### Espace client

- Inscription et authentification.
- Consultation des hôtels.
- Consultation des chambres disponibles.
- Création d'une réservation.
- Consultation de ses propres réservations.
- Annulation d'une réservation.

### Espace manager

- Consultation des clients.
- Gestion des réservations.
- Modification et confirmation des réservations.
- Consultation du tableau de bord.
- Consultation des statistiques mensuelles et historiques.
- Prédiction du risque d'annulation.
- Sélection d'un modèle de Machine Learning disponible.
- Consultation de l'historique des prédictions.

### Machine Learning

- Intégration des données hôtelières et météorologiques.
- Analyse exploratoire des données.
- Nettoyage et préparation des données.
- Feature Engineering.
- Entraînement des modèles de classification.
- Optimisation des hyperparamètres.
- Comparaison des performances.
- Interprétation des résultats.
- Prédiction de la probabilité d'annulation.

## 3. Technologies utilisées

| Domaine | Technologies |
|---|---|
| Langage principal | Python 3.13.7 |
| Analyse de données | Pandas, NumPy, SciPy |
| Visualisation | Matplotlib, Seaborn |
| Machine Learning | Scikit-learn, XGBoost |
| Sauvegarde des modèles | Joblib |
| Environnement d'expérimentation | Jupyter Notebook |
| Backend | Django, Django REST Framework |
| Authentification | JWT |
| Base de données | SQLite |
| Documentation API | Swagger, OpenAPI |
| Application mobile | Android, Java, XML |
| Tests automatisés | Pytest, Django Test |
| Gestion des versions | Git, GitHub |

## 4. Architecture générale

Le projet est organisé autour de trois composants principaux :

- Le module Machine Learning, responsable du traitement des données, de l'entraînement et des prédictions.
- Le backend Django, responsable de la logique métier, de la gestion des données et de l'exposition des services REST.
- L'application Android, destinée à communiquer avec le backend à travers les requêtes HTTP et les données JSON.

Le backend utilise les modèles Machine Learning sauvegardés au format Joblib pour effectuer les prédictions. Les résultats sont ensuite enregistrés dans la base de données SQLite.

## 5. Organisation du projet

```text
hotel-booking/
│
├── android/          # Application mobile Android
├── backend/          # Backend Django REST
├── configs/          # Fichiers de configuration
├── data/             # Données du projet
│   ├── raw/          # Données originales
│   ├── interim/      # Données intermédiaires
│   └── processed/    # Données préparées
├── docs/             # Documentation technique
├── models/           # Modèles ML sauvegardés
├── notebooks/        # Notebooks Machine Learning
├── scripts/          # Scripts utilitaires
├── src/              # Code source Machine Learning
│   └── hotel_ml/
├── tests/            # Tests Machine Learning
├── .env.example      # Exemple de configuration
├── .gitignore
├── pyproject.toml
├── requirements.txt
└── README.md
```

## 6. Données utilisées

Le projet utilise trois fichiers de données principaux :

| Fichier | Description |
|---|---|
| hotel_bookings.csv | Données des réservations hôtelières |
| meteo-faro.csv | Données météorologiques de Faro |
| meteo-Lisbon.csv | Données météorologiques de Lisbonne |

Les données sont intégrées afin de construire un dataset commun associant les caractéristiques des réservations aux informations météorologiques.

Après le nettoyage et le prétraitement, les données sont séparées en ensembles d'entraînement et de test.

Le système de prédiction utilise 29 variables d'entrée.

## 7. Modèles Machine Learning

Sept algorithmes de classification sont prévus dans le projet.

| Algorithme | État actuel |
|---|---|
| Logistic Regression | Intégré et testé |
| Decision Tree | Intégré et testé |
| Random Forest | Intégré et testé |
| K-Nearest Neighbors | Intégré et testé |
| Support Vector Machine | En attente de validation |
| Gradient Boosting | En attente de validation |
| XGBoost | En attente de validation |

La prédiction retourne :

- Une classe binaire : annulation probable ou non.
- Une probabilité d'annulation.
- Un pourcentage d'annulation.
- Un niveau de risque : faible, moyen ou élevé.

## 8. Installation et démarrage

### Prérequis

- Python 3.13.7
- Git
- Android Studio pour la partie mobile

### Création de l'environnement virtuel

```powershell
python -m venv .venv
```

### Activation sous Windows

```powershell
.\.venv\Scripts\Activate.ps1
```

### Installation des dépendances Machine Learning

```powershell
python -m pip install -r requirements.txt
```

### Configuration de l'environnement

```powershell
Copy-Item .env.example .env
```

Configurer ensuite la variable DJANGO_SECRET_KEY dans le fichier .env.

Les dépendances spécifiques au backend doivent également être installées avant son démarrage.

### Démarrage du backend

```powershell
cd backend
python manage.py migrate
python manage.py runserver
```

Le serveur de développement est accessible à l'adresse :

http://127.0.0.1:8000/

### Documentation Swagger

http://127.0.0.1:8000/api/docs/

### Administration Django

http://127.0.0.1:8000/admin/

## 9. Tests automatisés

Le projet contient des tests automatisés pour vérifier les fonctionnalités du backend et du module Machine Learning.

### Tests Machine Learning

Depuis la racine du projet :

```powershell
python -m pytest tests -v
```

### Tests Django

```powershell
cd backend
python manage.py test -v 2
```

### Résultats de validation

| Module | Tests exécutés | Tests réussis |
|---|---:|---:|
| Machine Learning | 36 | 36 |
| Backend Django | 46 | 46 |
| Total | 82 | 82 |

Lors de la dernière validation, tous les tests automatisés existants ont réussi.

## 10. Documentation technique

La documentation détaillée du projet sera disponible dans le dossier docs/.

- Architecture technique.
- Installation et configuration.
- Pipeline Machine Learning.
- Documentation de l'API REST.
- Application Android.
- Tests et validation.

## 11. État d'avancement

- Intégration des données : réalisée.
- Analyse exploratoire : réalisée.
- Prétraitement : réalisé.
- Quatre modèles Machine Learning : intégrés et testés.
- Trois modèles supplémentaires : en attente de validation.
- Backend Django : testé.
- Tests automatisés : validés.
- Documentation : en cours.
- Intégration Android : en cours de validation.
- Tests de bout en bout : à réaliser.

## 12. Contexte académique

Projet académique réalisé dans le cadre des modules de Machine Learning et de développement mobile à l'École Marocaine des Sciences de l'Ingénieur (EMSI).

Smart-Booking — Version 0.1.0.