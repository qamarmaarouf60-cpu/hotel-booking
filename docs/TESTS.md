# Tests et validation — Smart-Booking

## 1. Introduction

Les tests permettent de vérifier le fonctionnement du projet, de détecter les erreurs et de limiter les régressions après une modification du code.

Smart-Booking utilise plusieurs niveaux de validation :

- Tests unitaires Machine Learning.
- Tests automatisés Django.
- Tests d'intégration Machine Learning et backend.
- Tests fonctionnels de l'API.
- Tests de bout en bout avec Android.

## 2. Environnement de validation

| Élément | Valeur |
|---|---|
| Système d'exploitation | Windows |
| Python | 3.13.7 |
| Pytest | 9.2.0 |
| Base de données | SQLite |
| Framework backend | Django |
| Environnement | Environnement virtuel Python |

## 3. Tests Machine Learning

Les tests Machine Learning sont situés dans le dossier tests/.

### Commande d'exécution

```powershell
python -m pytest tests -v
```

### Résultats

| Fichier | Nombre de tests | Réussis |
|---|---:|---:|
| test_cleaning.py | 5 | 5 |
| test_evaluation.py | 6 | 6 |
| test_features.py | 6 | 6 |
| test_integration.py | 3 | 3 |
| test_predict.py | 8 | 8 |
| test_preprocessing.py | 8 | 8 |
| Total | 36 | 36 |

Temps d'exécution observé : 3,14 secondes.

### Nettoyage des données

Les tests vérifient :

- La suppression des doublons.
- Le traitement des valeurs manquantes.
- La conversion des types.
- La conversion des dates.
- La conservation des données originales.

### Évaluation des modèles

Les tests vérifient :

- Le calcul des métriques.
- Les prédictions parfaites.
- Les prédictions incorrectes.
- Les cas sans annulation prédite.
- L'affichage des métriques.
- L'évaluation d'un modèle.

### Feature Engineering

Les tests vérifient :

- La suppression des colonnes.
- La création des variables temporelles.
- La conservation des variables météorologiques.
- La séparation de la variable cible.
- La conservation du nombre de lignes.
- La conservation des données originales.

### Intégration des données

Les tests vérifient :

- La préparation des données météorologiques.
- L'organisation des données météorologiques par jour.
- L'association entre les hôtels et les villes.

### Prédictions

Les tests vérifient :

- Les niveaux de risque faible, moyen et élevé.
- La préparation d'une réservation.
- Les valeurs manquantes.
- Les colonnes obligatoires.
- L'ordre des colonnes.
- L'exécution complète d'une prédiction.

### Preprocessing

Les tests vérifient :

- La séparation Train/Test.
- La stratification.
- La suppression des variables redondantes.
- Le calcul des bornes.
- L'identification des variables.
- La standardisation.
- Le One Hot Encoding.
- La gestion des catégories inconnues.

## 4. Tests Django

Les tests Django sont situés dans backend/tests/.

### Commande d'exécution

```powershell
cd backend
python manage.py test -v 2
```

### Résultats

| Fichier | Nombre de tests | Réussis |
|---|---:|---:|
| test_accounts.py | 10 | 10 |
| test_bookings.py | 12 | 12 |
| test_crud_roles.py | 14 | 14 |
| test_predictions.py | 10 | 10 |
| Total | 46 | 46 |

Temps d'exécution observé : 10,718 secondes.

### Authentification

Les tests vérifient notamment :

- L'inscription.
- La connexion.
- Les identifiants incorrects.
- Les utilisateurs dupliqués.
- La confirmation du mot de passe.
- L'authentification JWT.
- Le renouvellement du token.
- La protection du rôle manager.

### Réservations

Les tests vérifient notamment :

- La validité des dates.
- Les disponibilités.
- Les chevauchements.
- La capacité des chambres.
- Le calcul du prix.
- Les transitions de statut.
- Les opérations de création et de modification.

### Permissions

Les tests vérifient les droits des clients et des managers.

Un client ne peut notamment pas modifier les réservations d'autres utilisateurs ni accéder aux fonctionnalités Machine Learning protégées.

### Prédictions

Les tests vérifient :

- La disponibilité des modèles.
- L'extraction automatique des variables.
- La sauvegarde des résultats.
- L'historique des prédictions.
- Les données manquantes.
- Les valeurs nulles.
- Les réservations annulées.
- Les permissions.
- L'indisponibilité des fichiers Joblib.

## 5. Tests d'intégration Machine Learning et Django

Des tests manuels complémentaires ont été réalisés depuis le shell Django.

### Vérification du backend

```powershell
python manage.py check
```

Résultat :

```text
System check identified no issues (0 silenced).
```

### Vérification des modèles

Les quatre modèles suivants ont été détectés comme disponibles :

- Logistic Regression.
- Decision Tree.
- Random Forest.
- KNN.

Les trois modèles SVM, Gradient Boosting et XGBoost ont été détectés comme indisponibles.

### Vérification du preprocessor

Le preprocessor a été chargé correctement.

Type :

```text
sklearn.compose._column_transformer.ColumnTransformer
```

Nombre de variables attendues : 29.

Aucune variable manquante ou supplémentaire n'a été détectée dans la réservation de test.

## 6. Test réel des prédictions

Une réservation fictive a été utilisée pour tester les quatre modèles disponibles.

| Modèle | Prédiction | Probabilité | Risque |
|---|---:|---:|---|
| Logistic Regression | 1 | 0.9792 | high |
| Decision Tree | 1 | 1.0000 | high |
| Random Forest | 1 | 0.8554 | high |
| KNN | 1 | 0.5886 | medium |

Les quatre modèles ont produit une prédiction sans erreur.

Ces résultats ne permettent pas de déterminer le meilleur modèle, car ils concernent une seule réservation.

## 7. Vérification de SQLite

La fonction executer_prediction() du backend a été utilisée pour tester l'enregistrement des prédictions.

| Modèle | Identifiant temporaire | Enregistrement |
|---|---:|---|
| Logistic Regression | 1 | Réussi |
| Decision Tree | 2 | Réussi |
| Random Forest | 3 | Réussi |
| KNN | 4 | Réussi |

Une transaction Django a été utilisée afin d'annuler les enregistrements fictifs après le test.

La vérification finale a confirmé :

```text
Nombre de predictions : 0
```

La base de données n'a donc pas conservé les prédictions fictives.

## 8. Gestion des erreurs

### Modèle indisponible

Test réalisé avec le modèle SVM.

Résultat :

```text
Ce modele n'est pas encore disponible.
```

### Modèle inexistant

Test réalisé avec un identifiant non reconnu.

Résultat :

```text
Ce modele n'est pas pris en charge.
```

Les deux erreurs ont été correctement gérées par le backend.

## 9. Bilan général

| Module | Tests exécutés | Réussis | Échecs |
|---|---:|---:|---:|
| Machine Learning | 36 | 36 | 0 |
| Django | 46 | 46 | 0 |
| Total | 82 | 82 | 0 |

Taux de réussite des tests automatisés existants : 100 %.

Temps cumulé observé : 13,858 secondes.

Les tests manuels d'intégration ne sont pas inclus dans le total des 82 tests automatisés.

## 10. Tests de bout en bout

Les scénarios suivants devront être réalisés avec l'application Android et le backend.

| Scénario | Résultat attendu | État |
|---|---|---|
| Inscription client | Compte créé | À tester |
| Connexion | Token JWT obtenu | À tester |
| Consultation des hôtels | Liste affichée | À tester |
| Recherche de chambres | Disponibilités affichées | À tester |
| Création d'une réservation | Réservation enregistrée | À tester |
| Consultation client | Réservations personnelles affichées | À tester |
| Connexion manager | Accès aux fonctionnalités autorisées | À tester |
| Consultation des réservations | Données affichées | À tester |
| Prédiction ML | Risque d'annulation affiché | À tester |
| Historique ML | Prédiction enregistrée et consultable | À tester |
| Annulation | Statut mis à jour | À tester |
| Gestion des erreurs | Message adapté | À tester |

## 11. Limites de la validation

Les tests existants ne garantissent pas l'absence de tous les bugs.

Les éléments suivants restent à vérifier :

- Les trois modèles Machine Learning supplémentaires.
- La comparaison finale des sept modèles.
- L'intégration des interfaces Android.
- La communication réseau Android et Django.
- Les parcours complets client et manager.

## 12. Conclusion

Les résultats obtenus confirment le bon fonctionnement des fonctionnalités couvertes par les tests automatisés et des quatre modèles Machine Learning actuellement disponibles.

La validation finale du projet nécessitera les tests de bout en bout après l'intégration complète des contributions de l'équipe.

