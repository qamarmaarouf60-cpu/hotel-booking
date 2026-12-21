# Machine Learning — Smart-Booking

## 1. Présentation

Le module Machine Learning constitue la partie prédictive du projet Smart-Booking.

Son objectif est de déterminer si une réservation hôtelière présente un risque d'annulation en utilisant les caractéristiques de la réservation et les données météorologiques.

## 2. Problématique

Les annulations peuvent entraîner des pertes financières, des chambres inoccupées et des difficultés de planification.

Le Machine Learning permet d'identifier les réservations présentant un risque d'annulation afin d'aider les managers dans leurs décisions.

## 3. Type de problème

Le projet repose sur un apprentissage supervisé de type classification binaire.

La variable cible est is_canceled.

| Valeur | Signification |
|---|---|
| 0 | Réservation non annulée |
| 1 | Réservation annulée |

Le modèle apprend à partir des réservations historiques pour effectuer des prédictions sur de nouvelles réservations.

## 4. Données utilisées

### Données hôtelières

Le fichier hotel_bookings.csv contient les caractéristiques des réservations hôtelières.

### Données météorologiques

Deux fichiers météorologiques sont utilisés :

- meteo-faro.csv.
- meteo-Lisbon.csv.

L'intégration de ces données permet d'étudier les relations entre les conditions météorologiques et les annulations.

## 5. Intégration des données

Les données météorologiques sont préparées et associées aux données hôtelières selon les informations géographiques et temporelles.

Le dataset intermédiaire est sauvegardé dans :

```text
data/interim/Dataset_complete.csv
```

## 6. Analyse exploratoire des données

L'analyse exploratoire permet de comprendre les données avant l'entraînement.

### Analyse univariée

Étude individuelle des variables :

- Distribution.
- Fréquences.
- Valeurs manquantes.
- Valeurs extrêmes.
- Répartition de la variable cible.

### Analyse bivariée

Étude des relations entre deux variables, notamment entre une caractéristique et la variable cible.

### Analyse multivariée

Étude des relations entre plusieurs variables afin d'identifier les interactions et les corrélations.

## 7. Nettoyage des données

Le nettoyage comprend notamment :

- Suppression des doublons.
- Traitement des valeurs manquantes.
- Conversion des types.
- Conversion des dates.
- Suppression des variables non pertinentes.
- Traitement des variables redondantes.

## 8. Feature Engineering

Le Feature Engineering consiste à sélectionner ou construire des variables utiles à la prédiction.

Le projet utilise notamment des variables temporelles dérivées des dates de réservation.

Le système de prédiction attend les 29 variables suivantes :

| Variable | Description |
|---|---|
| hotel | Type d'hôtel |
| lead_time | Délai entre réservation et arrivée |
| arrival_date_week_number | Numéro de semaine d'arrivée |
| stays_in_weekend_nights | Nombre de nuits de week-end |
| stays_in_week_nights | Nombre de nuits en semaine |
| adults | Nombre d'adultes |
| children | Nombre d'enfants |
| babies | Nombre de bébés |
| meal | Formule de repas |
| country | Pays du client |
| market_segment | Segment de marché |
| distribution_channel | Canal de distribution |
| is_repeated_guest | Client récurrent |
| previous_cancellations | Annulations précédentes |
| previous_bookings_not_canceled | Réservations précédentes non annulées |
| reserved_room_type | Type de chambre réservée |
| deposit_type | Type de dépôt |
| agent | Identifiant de l'agent |
| company | Identifiant de l'entreprise |
| customer_type | Type de client |
| adr | Tarif journalier moyen |
| required_car_parking_spaces | Places de parking demandées |
| total_of_special_requests | Nombre de demandes spéciales |
| temp_max | Température maximale |
| precip_sum | Précipitations cumulées |
| wind_mean | Vitesse moyenne du vent |
| cloud_mean | Couverture nuageuse moyenne |
| arrival_dayofweek | Jour de la semaine d'arrivée |
| arrival_month | Mois d'arrivée |

## 9. Prétraitement

### Séparation des données

Les données sont séparées en deux ensembles :

- Ensemble d'entraînement.
- Ensemble de test.

La stratification permet de conserver une répartition comparable des classes.

### Standardisation

La standardisation permet de mettre les variables numériques sur des échelles comparables.

Elle est particulièrement utile pour les algorithmes sensibles aux distances et aux échelles des variables.

### One Hot Encoding

Le One Hot Encoding transforme les variables catégorielles en représentations numériques utilisables par les modèles.

### ColumnTransformer

Le projet utilise un ColumnTransformer de Scikit-learn pour appliquer les transformations adaptées aux différentes colonnes.

Le preprocessor est sauvegardé dans :

```text
models/preprocessor.joblib
```

Pour éviter les fuites de données, les transformations nécessitant un apprentissage doivent être ajustées uniquement sur les données d'entraînement.

## 10. Organisation des données préparées

```text
data/processed/
├── X_train.csv
├── X_test.csv
├── X_train_raw.csv
├── X_test_raw.csv
├── y_train.csv
└── y_test.csv
```

Les fichiers X contiennent les variables explicatives.

Les fichiers y contiennent les valeurs de la variable cible.

## 11. Algorithmes de classification

### Logistic Regression

La régression logistique estime la probabilité d'appartenance à une classe.

Elle constitue un modèle de référence pour la classification binaire.

### Decision Tree

L'arbre de décision utilise une succession de conditions pour séparer les observations et produire une prédiction.

### Random Forest

Random Forest combine plusieurs arbres de décision afin d'améliorer la stabilité des prédictions.

### K-Nearest Neighbors

KNN effectue une classification en étudiant les observations les plus proches d'une nouvelle observation.

### Support Vector Machine

SVM cherche une frontière permettant de séparer les classes avec une marge adaptée.

### Gradient Boosting

Gradient Boosting construit successivement plusieurs modèles faibles afin de corriger progressivement les erreurs.

### XGBoost

XGBoost est une implémentation optimisée du gradient boosting intégrant notamment des mécanismes de régularisation.

## 12. Organisation des notebooks

| Notebook | Objectif |
|---|---|
| 01 | Intégration des données |
| 02 | Analyse univariée |
| 03 | Analyse bivariée |
| 04 | Analyse multivariée |
| 05 | Preprocessing |
| 06 | Logistic Regression |
| 07 | Decision Tree |
| 08 | Random Forest |
| 09 | KNN |
| 10 | SVM |
| 11 | Gradient Boosting |
| 12 | XGBoost |
| 13 | Optimisation des hyperparamètres |
| 14 | Comparaison et évaluation |
| 15 | Interprétation des modèles |

## 13. Optimisation des hyperparamètres

L'optimisation consiste à rechercher des paramètres permettant d'améliorer les performances des modèles.

Elle doit être réalisée sur les données d'entraînement, éventuellement avec une validation croisée, sans utiliser l'ensemble de test pour sélectionner les paramètres.

## 14. Évaluation des modèles

Les principales métriques utilisées pour comparer les modèles de classification sont :

- Accuracy : proportion totale de prédictions correctes.
- Precision : proportion de véritables annulations parmi les annulations prédites.
- Recall : proportion d'annulations réelles correctement détectées.
- F1-score : moyenne harmonique de la précision et du rappel.
- ROC-AUC : capacité à distinguer les deux classes.
- Matrice de confusion : répartition des prédictions correctes et incorrectes.

La comparaison finale doit être réalisée sur un ensemble de test commun.

## 15. Sauvegarde et intégration

Les modèles entraînés sont sauvegardés avec Joblib.

Django utilise le preprocessor et le modèle sélectionné pour effectuer une prédiction.

Le résultat contient :

- Le nom du modèle.
- La classe prédite.
- La probabilité d'annulation.
- Le pourcentage d'annulation.
- Le niveau de risque.

## 16. Résultats du test d'intégration

Une réservation fictive contenant les 29 variables attendues a été utilisée pour vérifier l'intégration des modèles.

| Modèle | Prédiction | Probabilité | Risque |
|---|---:|---:|---|
| Logistic Regression | 1 | 97,92 % | Élevé |
| Decision Tree | 1 | 100 % | Élevé |
| Random Forest | 1 | 85,54 % | Élevé |
| KNN | 1 | 58,86 % | Moyen |

Ces résultats correspondent à une seule réservation de test. Ils ne constituent pas une comparaison des performances générales des modèles.

## 17. État de validation

| Modèle | État |
|---|---|
| Logistic Regression | Intégré et testé |
| Decision Tree | Intégré et testé |
| Random Forest | Intégré et testé |
| KNN | Intégré et testé |
| SVM |Intégré et testé  |
| Gradient Boosting | Intégré et testé  |
| XGBoost | Intégré et testé  |

Les résultats définitifs des sept modèles devront être complétés après l'exécution des notebooks d'évaluation.
