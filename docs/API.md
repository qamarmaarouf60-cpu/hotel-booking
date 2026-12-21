# Documentation API REST — Smart-Booking

## 1. Présentation

L'API REST constitue le point de communication entre l'application Android et le backend Django.

Elle permet d'accéder aux fonctionnalités d'authentification, de gestion des réservations et de prédiction Machine Learning.

Les échanges sont réalisés au format JSON.

## 2. Adresse du serveur

Adresse locale de développement :

```text
http://127.0.0.1:8000/
```

Préfixe principal de l'API :

```text
/api/
```

## 3. Documentation Swagger

Le backend utilise DRF Spectacular pour générer une documentation OpenAPI.

| Service | Route |
|---|---|
| Interface Swagger | /api/docs/ |
| Schéma OpenAPI | /api/schema/ |
| Administration Django | /admin/ |

Swagger permet de consulter les endpoints, leurs méthodes HTTP, leurs paramètres et leurs formats de réponse.

## 4. Authentification JWT

Le système utilise JSON Web Token pour sécuriser l'accès aux ressources protégées.

Après une authentification réussie, le client peut utiliser un token d'accès pour effectuer des requêtes authentifiées.

Le token doit être transmis dans l'en-tête HTTP :

```text
Authorization: Bearer ACCESS_TOKEN
```

Le refresh token permet d'obtenir un nouveau token d'accès.

## 5. API Accounts

Cette application gère les utilisateurs et l'authentification.

| Endpoint | Fonctionnalité |
|---|---|
| /api/auth/register/ | Inscription |
| /api/auth/login/ | Connexion |
| /api/auth/refresh/ | Renouvellement du token |
| /api/auth/me/ | Consultation du profil |

### Exemple de connexion

```http
POST /api/auth/login/
Content-Type: application/json
```

Exemple indicatif de données :

```json
{
    "username": "client_test",
    "password": "mot_de_passe"
}
```

Le format exact des données doit être vérifié dans Swagger et dans les serializers.

## 6. API Hotels et Rooms

Ces endpoints permettent de consulter les établissements hôteliers, les chambres et leurs disponibilités.

| Endpoint | Fonctionnalité |
|---|---|
| /api/hotels/ | Liste des hôtels |
| /api/hotels/{pk}/ | Détails d'un hôtel |
| /api/hotels/{hotel_id}/rooms/ | Chambres d'un hôtel |
| /api/rooms/{pk}/ | Détails d'une chambre |
| /api/hotels/{hotel_id}/available-rooms/ | Chambres disponibles |

Les disponibilités dépendent notamment des dates demandées et des réservations existantes.

## 7. API Reservations

| Endpoint | Fonctionnalité |
|---|---|
| /api/reservations/ | Liste des réservations |
| /api/reservations/create/ | Création d'une réservation |
| /api/reservations/{pk}/ | Détails et opérations autorisées |
| /api/reservations/{pk}/status/ | Modification du statut |
| /api/reservations/{pk}/cancel/ | Annulation d'une réservation |

### Règles métier

Le backend vérifie notamment :

- La validité des dates.
- La disponibilité de la chambre.
- La capacité maximale.
- L'absence de chevauchement.
- L'état de la chambre.
- Les transitions de statut.
- Les permissions de l'utilisateur.

Le prix total est calculé automatiquement lors de la création d'une réservation et recalculé lorsque les dates sont modifiées.

## 8. API Clients et statistiques

| Endpoint | Fonctionnalité |
|---|---|
| /api/clients/ | Consultation des clients |
| /api/dashboard/ | Tableau de bord |
| /api/statistics/monthly/ | Statistiques mensuelles |
| /api/statistics/historical/ | Statistiques historiques |

Ces fonctionnalités sont destinées principalement à la gestion hôtelière.

## 9. API Machine Learning

### 9.1. Endpoints généraux

| Endpoint | Fonctionnalité |
|---|---|
| /api/predictions/ | Historique général des prédictions |
| /api/predictions/predict/ | Exécution d'une prédiction |
| /api/predictions/models/ | Modèles disponibles |
| /api/predictions/features/ | Variables attendues |
| /api/predictions/{pk}/ | Détails d'une prédiction |

### 9.2. Prédictions associées aux réservations

| Endpoint | Fonctionnalité |
|---|---|
| /api/predictions/reservations/{pk}/features/ | Extraction des variables d'une réservation |
| /api/predictions/reservations/{pk}/predict/ | Prédiction associée à une réservation |
| /api/predictions/reservations/{pk}/history/ | Historique ML d'une réservation |

Le paramètre pk correspond à l'identifiant de la réservation pour ces trois routes.

### 9.3. Modèles disponibles

Le backend reconnaît les identifiants suivants :

- logistic_regression
- decision_tree
- random_forest
- knn
- svm
- gradient_boosting
- xgboost

La disponibilité dépend de la présence des fichiers Joblib nécessaires et de l'activation du modèle dans le backend.

Exemple d'un élément retourné par le service de disponibilité :

```json
{
    "name": "logistic_regression",
    "label": "Logistic Regression",
    "available": true
}
```

### 9.4. Résultat Machine Learning

Exemple de résultat obtenu directement depuis la fonction Python predire_reservation :

```json
{
    "modele": "logistic_regression",
    "prediction": 1,
    "statut": "Annulation probable",
    "probabilite_annulation": 0.9792,
    "pourcentage_annulation": 97.92,
    "niveau_risque": "Eleve"
}
```

Ce résultat est ensuite traité par Django avant son enregistrement et sa sérialisation.

Le format exact de la réponse HTTP doit être consulté dans Swagger.

## 10. Gestion des permissions

Le système distingue deux rôles principaux : client et manager.

| Fonctionnalité | Client | Manager |
|---|---|---|
| Consultation des hôtels | Oui | Oui |
| Recherche de chambres disponibles | Oui | Oui |
| Création de ses réservations | Oui | Selon permissions |
| Création pour un autre client | Non | Oui |
| Consultation des réservations d'autres clients | Non | Selon permissions |
| Annulation de ses réservations | Oui | Selon règles métier |
| Modification des réservations | Non | Oui |
| Suppression des réservations | Non | Sous conditions |
| Prédictions Machine Learning | Non | Oui |
| Filtrage par risque ML | Non | Oui |

Un utilisateur ne peut pas devenir manager simplement en demandant ce rôle lors de son inscription.

## 11. Gestion des erreurs

Les codes HTTP standards permettent d'indiquer le résultat d'une requête.

| Code | Signification |
|---|---|
| 200 | Requête réussie |
| 201 | Ressource créée |
| 204 | Opération réussie sans contenu |
| 400 | Données invalides |
| 401 | Authentification nécessaire ou invalide |
| 403 | Accès interdit |
| 404 | Ressource introuvable |
| 503 | Service temporairement indisponible |

Le code 503 est notamment testé lorsque les fichiers nécessaires à une prédiction sont indisponibles.

Les autres codes constituent les conventions HTTP générales ; leur utilisation exacte dépend de chaque endpoint.

## 12. Validation de l'API

Les tests Django couvrent notamment :

- L'authentification.
- La gestion des réservations.
- Les permissions.
- La protection des ressources.
- Les prédictions.
- Les données manquantes.
- L'indisponibilité des modèles.

Les 46 tests Django existants ont réussi lors de la dernière validation.

## 13. Conclusion

L'API REST centralise les fonctionnalités métier et permet à l'application Android de communiquer avec le système Machine Learning sans exécuter directement les modèles sur le téléphone.

Les méthodes HTTP, paramètres et schémas détaillés doivent être consultés dans la documentation Swagger générée par le backend.

