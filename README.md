# Smart-Booking

## Présentation du projet

Smart-Booking est un projet académique de Machine Learning
consacré à la prédiction des annulations de réservations
hôtelières.

Le projet combine l'analyse de données, la modélisation
prédictive et le développement d'une application web
permettant d'exploiter les modèles entraînés.

L'objectif principal est d'aider les gestionnaires d'hôtels
à anticiper les annulations, à identifier les réservations
à risque et à améliorer la gestion des réservations.

## 1. Problématique

Les annulations de réservations représentent un problème
important pour les établissements hôteliers. Elles peuvent
entraîner des pertes de revenus, une diminution du taux
d'occupation et des difficultés de planification.

Comment exploiter les données historiques des réservations
et les informations météorologiques afin de prédire le risque
d'annulation d'une réservation hôtelière ?

## 2. Objectifs

- Intégrer les données hôtelières et météorologiques.
- Identifier les facteurs associés aux annulations.
- Réaliser des analyses univariées, bivariées et multivariées.
- Nettoyer et préparer les données.
- Entraîner plusieurs modèles de classification.
- Optimiser les hyperparamètres des modèles.
- Comparer leurs performances.
- Interpréter les résultats du Machine Learning.
- Intégrer les modèles dans une API REST.
- Développer une application web de gestion et de prédiction.

## 3. Technologies utilisées

| Domaine                | Technologies                       |
| ---------------------- | ---------------------------------- |
| Langage principal      | Python                             |
| Analyse des données    | Pandas, NumPy, SciPy               |
| Visualisation          | Matplotlib, Seaborn                |
| Machine Learning       | Scikit-learn, XGBoost              |
| Sauvegarde des modèles | Joblib                             |
| Expérimentation        | Jupyter Notebook                   |
| Backend                | Django, Django REST Framework      |
| Frontend               | React, JavaScript, HTML, CSS, Vite |
| Authentification       | JWT                                |
| Base de données        | SQLite                             |
| Documentation API      | Swagger, OpenAPI                   |
| Tests                  | Pytest, Django Test                |
| Gestion des versions   | Git, GitHub                        |

## 4. Architecture générale

Le projet repose sur trois composants principaux :

- Un module Machine Learning chargé de la préparation
  des données, de l'entraînement, de l'évaluation
  et de la prédiction.

- Un backend Django REST Framework chargé de
  l'authentification, de la logique métier, de la gestion
  des réservations et de l'exécution des prédictions.

- Un frontend React permettant au gestionnaire
  de visualiser les analyses, de gérer les réservations
  et de simuler les prédictions.

```mermaid
flowchart TD
    A[Frontend React] <-->|API REST et JWT| B[Backend Django]
    B <-->|ORM| C[(SQLite)]
    B --> D[Module Machine Learning]
    D --> E[Préprocesseur sauvegardé]
    E --> F[Modèles entraînés]
    F --> G[Résultat de prédiction]
    G --> B
```

Le frontend ne communique pas directement avec la base
de données ou les modèles Machine Learning.

Les traitements sont réalisés par le backend Django,
qui retourne les résultats au frontend et enregistre
les prédictions dans SQLite.

## 5. Organisation du projet

```text
hotel-booking/
│
├── backend/
│   ├── apps/
│   │   ├── accounts/
│   │   ├── bookings/
│   │   ├── predictions/
│   │   └── presentation/
│   ├── config/
│   ├── tests/
│   ├── manage.py
│   └── requirements.txt
│
├── frontend/
│   ├── src/
│   │   ├── api.js
│   │   ├── main.js
│   │   ├── schema.js
│   │   └── styles.css
│   ├── index.html
│   ├── package.json
│   └── vite.config.js
│
├── configs/
├── data/
│   ├── raw/
│   ├── interim/
│   └── processed/
│
├── docs/
├── models/
├── notebooks/
├── scripts/
├── src/
│   └── hotel_ml/
│       ├── algorithms/
│       ├── cleaning.py
│       ├── config.py
│       ├── evaluation.py
│       ├── features.py
│       ├── integration.py
│       ├── pipeline.py
│       ├── predict.py
│       ├── preprocessing.py
│       ├── train.py
│       └── tuning.py
│
├── tests/
├── .env.example
├── .gitignore
├── pyproject.toml
├── requirements.txt
└── README.md
```

## 6. Sources de données

Le projet utilise trois fichiers principaux.

| Dataset            | Description                                     |
| ------------------ | ----------------------------------------------- |
| hotel_bookings.csv | Données historiques des réservations hôtelières |
| meteo-faro.csv     | Données météorologiques de Faro                 |
| meteo-Lisbon.csv   | Données météorologiques de Lisbonne             |

Les données météorologiques sont agrégées par journée
et associées aux réservations selon la ville de l'hôtel
et la date d'arrivée.

Le résultat de l'intégration est enregistré dans :

data/interim/Dataset_complete.csv

### Dimensions des données

| Indicateur                                  |  Valeur |
| ------------------------------------------- | ------: |
| Nombre de réservations initiales            | 119 390 |
| Nombre de colonnes après intégration        |      38 |
| Nombre de réservations après nettoyage      |  87 396 |
| Ensemble d'entraînement                     |  69 916 |
| Ensemble de test                            |  17 480 |
| Variables explicatives avant transformation |      29 |
| Variables après transformation              |      97 |

La variable cible est `is_canceled`.

- 0 : réservation non annulée.
- 1 : réservation annulée.

## 7. Analyse exploratoire des données

L'analyse exploratoire comporte trois phases.

### Analyse univariée

- Étude des variables quantitatives et qualitatives.
- Analyse des distributions.
- Identification des valeurs aberrantes.
- Étude de la distribution de la variable cible.

### Analyse bivariée

- Étude des relations entre les variables.
- Analyse des corrélations.
- Étude des relations avec la variable cible.
- Identification des variables redondantes.

### Analyse multivariée

- Tableaux de contingence.
- Test du Khi-deux.
- V de Cramér.
- Analyse Factorielle des Correspondances (AFC).
- Analyse des Correspondances Multiples (ACM).
- Analyse en Composantes Principales (ACP).

## 8. Prétraitement des données

Le prétraitement comporte les étapes suivantes :

1. Suppression des doublons.
2. Traitement des valeurs manquantes.
3. Conversion des types.
4. Suppression des variables non pertinentes
   ou susceptibles de provoquer une fuite d'information.
5. Feature Engineering.
6. Séparation stratifiée Train/Test.
7. Traitement des valeurs aberrantes.
8. Gestion des catégories rares.
9. Standardisation des variables numériques.
10. Encodage One-Hot des variables catégorielles.

La séparation des données est réalisée avec :

- 80 % pour l'entraînement.
- 20 % pour le test.
- random_state = 42.

Le préprocesseur est ajusté sur les données
d'entraînement et appliqué ensuite aux données de test.

Il est sauvegardé dans :

models/preprocessor.joblib

Les mêmes transformations sont utilisées lors
des prédictions effectuées par Django.

## 9. Modélisation Machine Learning

Sept algorithmes de classification supervisée
sont entraînés et comparés :

- Logistic Regression.
- Decision Tree.
- Random Forest.
- K-Nearest Neighbors.
- Support Vector Machine.
- Gradient Boosting.
- XGBoost.

Différentes techniques sont utilisées pour tenir compte
du déséquilibre des classes, notamment la pondération
des classes lorsque l'algorithme le permet.

L'optimisation des hyperparamètres est réalisée
par recherche sur grille et validation croisée.

Les modèles entraînés sont sauvegardés au format Joblib,
dans le dossier models/.

## 10. Évaluation et comparaison des modèles

Les modèles sont évalués à l'aide des métriques suivantes :

- Accuracy.
- Precision.
- Recall.
- F1-score.
- ROC-AUC.
- Matrice de confusion.

### Résultats sur l'ensemble de test

| Modèle              | Accuracy | Precision |  Recall | F1-score | ROC-AUC |
| ------------------- | -------: | --------: | ------: | -------: | ------: |
| Logistic Regression |  75,82 % |   54,04 % | 80,50 % |  64,67 % | 85,12 % |
| Decision Tree       |  77,86 % |   56,62 % | 83,18 % |  67,38 % | 88,00 % |
| Random Forest       |  82,47 % |   64,72 % | 79,67 % |  71,42 % | 90,43 % |
| KNN                 |  75,99 % |   56,85 % | 52,51 % |  54,59 % | 78,40 % |
| SVM                 |  78,35 % |   57,23 % | 84,00 % |  68,08 % | 88,44 % |
| Gradient Boosting   |  80,08 % |   59,63 % | 85,27 % |  70,18 % | 90,06 % |
| XGBoost             |  81,86 % |   62,72 % | 83,83 % |  71,76 % | 90,88 % |

### Sélection du modèle final

Gradient Boosting est retenu comme modèle de référence
sur la base du F1-score de validation.

Ses performances sont :

- F1-score de validation : 69,08 %.
- Accuracy sur le test : 80,08 %.
- Recall sur le test : 85,27 %.
- F1-score sur le test : 70,18 %.
- ROC-AUC sur le test : 90,06 %.

Gradient Boosting présente également le meilleur rappel
sur l'ensemble de test parmi les modèles comparés.

Le rappel est une métrique particulièrement importante
dans ce projet, car il mesure la capacité du modèle
à identifier les réservations réellement annulées.

Les sept modèles restent accessibles dans l'application
pour permettre la comparaison de leurs prédictions.

## 11. Interprétation du modèle

L'interprétation est réalisée à l'aide de la méthode
Permutation Importance.

Les variables les plus importantes pour les performances
du modèle retenu comprennent notamment :

- Le délai de réservation.
- Certaines modalités du pays du client.
- Certaines modalités de l'agence de réservation.
- Les places de parking demandées.
- Le nombre de demandes spéciales.

L'importance d'une variable mesure sa contribution
à la performance prédictive et ne prouve pas
une relation de causalité.

## 12. Organisation des notebooks

| Notebook                           | Description                                  |
| ---------------------------------- | -------------------------------------------- |
| 01_integration.ipynb               | Intégration des datasets                     |
| 02_analyse_univariée.ipynb         | Analyse univariée                            |
| 03_analyse_bivariée.ipynb          | Analyse bivariée                             |
| 04_analyse_multivariee.ipynb       | Analyse multivariée                          |
| 05_preprocessing.ipynb             | Nettoyage et prétraitement                   |
| 06_model_logistic_regression.ipynb | Régression logistique                        |
| 07_model_decision_tree.ipynb       | Arbre de décision                            |
| 08_model_random_forest.ipynb       | Forêt aléatoire                              |
| 09_model_knn.ipynb                 | KNN                                          |
| 10_model_svm.ipynb                 | SVM                                          |
| 11_model_gradient_boosting.ipynb   | Gradient Boosting                            |
| 12_model_xgboost.ipynb             | XGBoost                                      |
| 13_hyperparameter_tuning.ipynb     | Optimisation et synthèse des hyperparamètres |
| 14_comparison_evaluation.ipynb     | Comparaison et évaluation                    |
| 15_model_interpretability.ipynb    | Interprétation du modèle                     |

## 13. Application web

L'application web propose un espace gestionnaire
permettant d'exploiter les résultats du projet.

### Tableau de bord

- Indicateurs du dataset.
- Statistiques des réservations.
- Présentation du modèle retenu.
- Visualisation des performances.

### Données et analyses

- Présentation des données historiques.
- Visualisation des analyses univariées.
- Visualisation des analyses bivariées.
- Visualisation des analyses multivariées.

### Comparaison des modèles

- Comparaison des métriques.
- Consultation des hyperparamètres.
- Visualisation des courbes ROC.
- Matrice de confusion.

### Simulation de prédiction

- Formulaire des 29 variables explicatives.
- Chargement d'une réservation du dataset de test.
- Sélection d'une réservation enregistrée dans SQLite.
- Sélection du modèle Machine Learning.
- Comparaison des prédictions des sept modèles.
- Affichage de la probabilité estimée d'annulation.
- Affichage du niveau de risque.

### Gestion des réservations

- Consultation des réservations.
- Création d'une réservation.
- Modification d'une réservation.
- Recherche des chambres disponibles.
- Confirmation et annulation des réservations.
- Suppression selon les règles métier.

### Historique des prédictions

Les prédictions sont enregistrées dans SQLite
afin de conserver leur historique et de permettre
leur consultation ultérieure.

## 14. Niveaux de risque

| Probabilité estimée d'annulation | Niveau de risque |
| -------------------------------- | ---------------- |
| Inférieure à 30 %                | Faible           |
| De 30 % à moins de 70 %          | Moyen            |
| Supérieure ou égale à 70 %       | Élevé            |

Ces seuils constituent des règles d'aide à la décision
et non une garantie d'annulation.

## 15. Installation

### Prérequis

- Python 3.13.
- Node.js.
- npm.
- Git.

### Création de l'environnement virtuel

Depuis la racine du projet :

```powershell
python -m venv .venv
```

Activation sous Windows :

```powershell
.\.venv\Scripts\Activate.ps1
```

### Installation des dépendances Python

```powershell
python -m pip install -r requirements.txt

python -m pip install -r backend/requirements.txt
```

### Configuration de l'environnement

Si le fichier .env n'existe pas :

```powershell
Copy-Item .env.example .env
```

Configurer une clé DJANGO_SECRET_KEY
dans le fichier .env.

Les données et les modèles sauvegardés doivent
être disponibles dans leurs dossiers respectifs
pour utiliser la simulation et les analyses.

## 16. Démarrage de l'application

### Terminal 1 : Backend Django

Depuis la racine du projet :

```powershell
python backend/manage.py migrate

python backend/manage.py check

python backend/manage.py runserver 127.0.0.1:8000
```

Backend :

http://127.0.0.1:8000/

Documentation Swagger :

http://127.0.0.1:8000/api/docs/

Administration Django :

http://127.0.0.1:8000/admin/

### Terminal 2 : Frontend React

```powershell
cd frontend

npm.cmd install

npm.cmd run dev
```

Application web :

http://127.0.0.1:5173/

L'accès à l'espace de gestion et de prédiction
nécessite un compte ayant le rôle manager.

Le frontend utilise un proxy Vite pour transmettre
les requêtes API au backend Django.

## 17. Tests automatisés

Le projet comporte des tests pour le module
Machine Learning et le backend Django.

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

### Couverture fonctionnelle

- Intégration des données.
- Nettoyage.
- Feature Engineering.
- Prétraitement.
- Évaluation.
- Prédiction.
- Authentification.
- Permissions et rôles.
- Gestion des réservations.

Le projet contient 36 tests Machine Learning
et 46 tests backend Django.

### Résultats des tests automatisés

| Module           | Tests exécutés | Tests réussis |
| ---------------- | -------------: | ------------: |
| Machine Learning |             36 |            36 |
| Backend Django   |             46 |            46 |
| Total            |             82 |            82 |

Taux de réussite : 100 %.

Aucune erreur détectée lors de la validation automatisée.

## 18. Limites et perspectives

Les principales limites du projet concernent :

- L'utilisation de données historiques datant
  de 2015 à 2017.
- L'utilisation de conditions météorologiques
  observées à la date d'arrivée, qui ne sont pas
  nécessairement disponibles au moment de la réservation.
- La possibilité d'améliorer la validation croisée
  en intégrant le préprocesseur à chaque pli.
- La vérification des observations présentant
  des caractéristiques identiques dans Train et Test.
- La calibration des probabilités d'annulation.

Les perspectives d'amélioration comprennent :

- L'utilisation de données hôtelières plus récentes.
- L'évaluation sur des périodes chronologiques distinctes.
- Une comparaison des modèles avec et sans météo.
- L'intégration de prévisions météorologiques disponibles
  au moment de la réservation.
- L'amélioration et la surveillance des modèles
  dans un environnement de production.

## 19. Conclusion

Smart-Booking propose une solution complète
de prédiction des annulations hôtelières.

Le projet couvre les différentes étapes d'une démarche
Machine Learning, depuis l'intégration des données
jusqu'à l'exploitation des modèles dans une application web.

L'intégration de React, Django REST Framework et SQLite
permet de rendre les résultats du Machine Learning
accessibles au gestionnaire hôtelier.

Le système constitue une solution académique d'aide
à la décision qui peut contribuer à une meilleure
anticipation des annulations et à l'optimisation
de la gestion des réservations.

---

Projet académique - Machine Learning

École Marocaine des Sciences de l'Ingénieur - EMSI

Smart-Booking - Version 1.0.0