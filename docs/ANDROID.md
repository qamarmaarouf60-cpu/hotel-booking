# Application Android — Smart-Booking

## 1. Présentation

L'application Android constitue l'interface utilisateur du projet Smart-Booking.

Elle est destinée à permettre aux clients de gérer leurs réservations et aux managers de superviser les activités hôtelières.

L'application communique avec le backend Django à travers une API REST.

## 2. Technologies

| Technologie | Utilisation |
|---|---|
| Java | Logique de l'application |
| XML | Interfaces graphiques |
| Android SDK | Développement mobile |
| Android Studio | Environnement de développement |
| Gradle | Compilation et dépendances |
| HTTP | Communication avec le backend |
| JSON | Échange de données |
| JWT | Authentification |

## 3. Organisation générale

L'application mobile est située dans le dossier android/ du projet.

L'organisation fonctionnelle cible distingue :

- Les interfaces graphiques.
- La logique applicative.
- La communication réseau.
- La gestion de l'authentification.
- La gestion des données reçues depuis l'API.

Les noms exacts des packages, classes Java et fichiers XML devront être documentés après l'intégration finale des contributions Android.

## 4. Authentification

L'application doit permettre à l'utilisateur de :

- Créer un compte client.
- Se connecter.
- Consulter son profil.
- Maintenir une session authentifiée.
- Se déconnecter.

Le backend vérifie les identifiants et fournit les tokens JWT nécessaires aux requêtes protégées.

## 5. Espace client

### Consultation des hôtels

Le client peut consulter les établissements disponibles et leurs informations.

### Recherche de chambres

Le client sélectionne un hôtel et recherche les chambres disponibles selon les dates souhaitées.

### Création d'une réservation

Le client sélectionne une chambre et transmet les informations nécessaires au backend.

Le backend vérifie les données et calcule le prix total.

### Consultation des réservations

Le client peut consulter uniquement ses propres réservations.

### Annulation

Le client peut demander l'annulation d'une réservation selon les règles métier définies par le backend.

## 6. Espace manager

### Tableau de bord

Le manager dispose d'un espace destiné à présenter les principales informations relatives à la gestion hôtelière.

### Gestion des clients

Le manager peut consulter les clients et utiliser les fonctionnalités autorisées par le backend.

### Gestion des réservations

Le manager peut créer, modifier, confirmer ou annuler les réservations selon les permissions et les règles métier.

### Statistiques

Les statistiques mensuelles et historiques permettent de suivre l'activité hôtelière.

### Prédiction Machine Learning

Le manager peut sélectionner une réservation et demander une estimation du risque d'annulation.

L'application doit afficher notamment :

- Le modèle utilisé.
- La classe prédite.
- La probabilité d'annulation.
- Le niveau de risque.

### Historique des prédictions

Le manager peut consulter les prédictions précédemment enregistrées.

## 7. Communication avec le backend

```mermaid
sequenceDiagram
    participant U as Utilisateur
    participant A as Application Android
    participant D as Django REST API
    participant DB as SQLite

    U->>A: Effectuer une action
    A->>D: Requete HTTP
    D->>D: Verification JWT et permissions
    D->>DB: Operation sur les donnees
    DB-->>D: Resultat
    D-->>A: Reponse JSON
    A-->>U: Affichage du resultat
```

L'application Android ne communique pas directement avec SQLite.

Toutes les opérations métier passent par Django.

## 8. Intégration Machine Learning

Les modèles Machine Learning sont exécutés dans le backend.

L'application Android transmet une demande de prédiction à Django et reçoit le résultat au format JSON.

Cette architecture évite d'intégrer les bibliothèques Python et les modèles Joblib directement dans l'application mobile.

## 9. Configuration réseau

### Émulateur Android

Adresse généralement utilisée :

```text
http://10.0.2.2:8000/
```

### Téléphone physique

Le téléphone et l'ordinateur doivent être connectés à un réseau permettant leur communication.

L'adresse IPv4 locale de l'ordinateur peut être obtenue avec :

```powershell
ipconfig
```

Exemple indicatif :

```text
http://192.168.1.10:8000/
```

L'adresse doit être remplacée par celle de l'ordinateur utilisé.

### Démarrage de Django

```powershell
cd backend
python manage.py runserver 0.0.0.0:8000
```

Les paramètres ALLOWED_HOSTS, le pare-feu et la configuration réseau Android doivent autoriser cette communication.

## 10. Sécurité

L'application doit transmettre le token JWT pour les requêtes protégées.

Les permissions doivent être vérifiées par le backend et non uniquement par l'interface Android.

Les tokens et mots de passe ne doivent pas être affichés dans les journaux de l'application.

L'utilisation de HTTPS est nécessaire pour un déploiement sécurisé.

## 11. Gestion des erreurs

L'application doit informer l'utilisateur dans les situations suivantes :

- Identifiants incorrects.
- Session expirée.
- Connexion réseau indisponible.
- Chambre indisponible.
- Données de réservation invalides.
- Accès interdit.
- Modèle Machine Learning indisponible.
- Erreur du serveur.

## 12. Tests fonctionnels à réaliser

| Scénario | État |
|---|---|
| Inscription depuis Android | À valider |
| Connexion depuis Android | À valider |
| Consultation des hôtels | À valider |
| Recherche de chambres | À valider |
| Création d'une réservation | À valider |
| Annulation d'une réservation | À valider |
| Accès manager | À valider |
| Consultation du tableau de bord | À valider |
| Consultation des statistiques | À valider |
| Prédiction Machine Learning | À valider |
| Historique des prédictions | À valider |
| Déconnexion | À valider |

## 13. État d'avancement

Les fonctionnalités correspondantes du backend sont en grande partie couvertes par les tests Django.

L'intégration finale des interfaces Android client et manager doit être vérifiée après la récupération des contributions des membres de l'équipe.

Les fonctionnalités présentées dans ce document décrivent le fonctionnement cible de l'application mobile.

