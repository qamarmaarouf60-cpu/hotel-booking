# Architecture technique — Smart-Booking

## 1. Introduction

Smart-Booking repose sur une architecture modulaire permettant de séparer le traitement des données, la logique métier, le stockage et l'interface utilisateur.

Cette séparation facilite le développement en équipe, la maintenance, les tests et l'évolution du projet.

## 2. Architecture globale

```mermaid
flowchart TD
    A[Application Android - Java et XML]
    B[Django REST API]
    C[Module Accounts]
    D[Module Bookings]
    E[Module Predictions]
    F[(SQLite)]
    G[Module Machine Learning]
    H[Preprocessor Joblib]
    I[Modeles Joblib]

    A <-->|HTTP - JSON - JWT| B
    B --> C
    B --> D
    B --> E
    C --> F
    D --> F
    E --> F
    E --> G
    G --> H
    G --> I
```

L'application Android communique avec le backend Django à travers une API REST.

Le backend assure la gestion des utilisateurs, des réservations et des prédictions. Il communique avec la base de données SQLite et le module Machine Learning.

## 3. Architecture Machine Learning

Le module Machine Learning est développé en Python et organisé dans le dossier src/hotel_ml/.

Il est responsable de l'intégration des données, du nettoyage, de la préparation des variables, de l'entraînement et de l'utilisation des modèles.

### 3.1. Pipeline Machine Learning

```mermaid
flowchart TD
    A[Donnees hotelieres]
    B[Donnees meteorologiques]
    C[Integration des donnees]
    D[Analyse exploratoire]
    E[Nettoyage et Feature Engineering]
    F[Separation Train et Test]
    G[Preprocessing]
    H[Entrainement des modeles]
    I[Evaluation et comparaison]
    J[Sauvegarde Joblib]
    K[Integration Django]

    A --> C
    B --> C
    C --> D
    D --> E
    E --> F
    F --> G
    G --> H
    H --> I
    I --> J
    J --> K
```

### 3.2. Organisation des modules Python

| Fichier ou dossier | Responsabilité |
|---|---|
| algorithms/ | Implémentation des algorithmes de classification |
| pipeline.py | Organisation des traitements Machine Learning |
| train.py | Entraînement des modèles |
| tuning.py | Optimisation des hyperparamètres |
| predict.py | Prédiction des annulations |

### 3.3. Sauvegarde des modèles

Les modèles entraînés sont sauvegardés au format Joblib dans le dossier models/.

Le preprocessor est également sauvegardé afin de reproduire les transformations nécessaires lors d'une nouvelle prédiction.

Les modèles actuellement disponibles sont :

- logistic_regression.joblib
- decision_tree.joblib
- random_forest.joblib
- knn.joblib

Le fichier preprocessor.joblib contient le preprocessor utilisé pour transformer les 29 variables d'entrée.

## 4. Architecture du backend Django

Le backend est organisé en trois applications principales.

### 4.1. Application Accounts

Cette application est responsable de la gestion des utilisateurs.

Ses principales fonctionnalités sont :

- Inscription.
- Authentification.
- Génération et renouvellement des tokens JWT.
- Consultation du profil.
- Gestion des permissions.

### 4.2. Application Bookings

Cette application contient les fonctionnalités métier liées à la gestion hôtelière.

Elle assure notamment :

- La consultation des hôtels.
- La consultation des chambres.
- La vérification des disponibilités.
- La création et la modification des réservations.
- La confirmation et l'annulation des réservations.
- Le calcul des prix.
- La consultation du tableau de bord.
- La consultation des statistiques.

### 4.3. Application Predictions

Cette application assure la communication entre Django et le module Machine Learning.

Elle permet de :

- Identifier les modèles disponibles.
- Récupérer les variables attendues.
- Préparer les données d'une réservation.
- Exécuter une prédiction.
- Enregistrer les résultats.
- Consulter l'historique des prédictions.

Le fichier services.py assure notamment l'intégration des modèles Machine Learning dans le backend.

## 5. Architecture de la base de données

Smart-Booking utilise SQLite comme système de gestion de base de données.

La base de données permet de conserver les informations relatives aux utilisateurs, aux hôtels, aux chambres, aux réservations et aux prédictions.

Django utilise son ORM pour effectuer les opérations sur la base de données sans nécessiter l'écriture systématique de requêtes SQL.

## 6. Architecture de l'application Android

L'application mobile est développée en Java avec des interfaces XML.

Elle est destinée à proposer deux espaces principaux.

### Espace client

Le client peut consulter les hôtels, rechercher des chambres disponibles, effectuer des réservations et consulter ses propres réservations.

### Espace manager

Le manager peut gérer les réservations, consulter les statistiques et utiliser les fonctionnalités de prédiction Machine Learning.

L'application communique avec Django à travers des requêtes HTTP et des réponses JSON. L'accès aux fonctionnalités protégées repose sur l'authentification JWT.

L'intégration complète des interfaces Android reste à valider.

## 7. Fonctionnement d'une prédiction

```mermaid
sequenceDiagram
    participant M as Manager
    participant A as Android
    participant D as Django REST API
    participant S as Service Predictions
    participant P as Preprocessor
    participant ML as Modele ML
    participant DB as SQLite

    M->>A: Demander une prediction
    A->>D: Requete HTTP avec JWT
    D->>S: Executer la prediction
    S->>P: Transformer les 29 variables
    P-->>S: Donnees transformees
    S->>ML: Effectuer la prediction
    ML-->>S: Classe et probabilite
    S->>DB: Enregistrer le resultat
    S-->>D: Resultat de la prediction
    D-->>A: Reponse JSON
    A-->>M: Afficher le niveau de risque
```

Le système transforme les données de réservation avant de les transmettre au modèle sélectionné.

Le résultat contient une prédiction binaire, une probabilité d'annulation et un niveau de risque.

La liaison entre Django, les quatre modèles disponibles et SQLite a été vérifiée avec succès.

Le parcours complet depuis Android représente le fonctionnement cible et doit encore être testé.

## 8. Sécurité

Le backend utilise l'authentification JWT et des permissions permettant de limiter les fonctionnalités accessibles selon le rôle de l'utilisateur.

Les clients ne peuvent pas accéder aux fonctionnalités de prédiction réservées aux managers.

Les tests automatisés vérifient notamment la protection des ressources et l'interdiction d'accéder aux réservations appartenant à d'autres utilisateurs.

## 9. Avantages de l'architecture

- Séparation des responsabilités.
- Organisation du travail en équipe.
- Réutilisation du code Machine Learning.
- Communication standardisée avec une API REST.
- Facilité de maintenance.
- Possibilité d'ajouter de nouveaux modèles.
- Possibilité de tester séparément les composants.

## 10. Conclusion

L'architecture de Smart-Booking permet de combiner les fonctionnalités d'une application de gestion hôtelière avec un système de prédiction des annulations.

La séparation entre Android, Django, SQLite et Machine Learning permet de développer et de valider progressivement les différentes parties du système.

