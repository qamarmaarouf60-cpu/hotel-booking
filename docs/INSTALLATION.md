# Installation et configuration — Smart-Booking

## 1. Prérequis

Avant de commencer l'installation du projet, il est nécessaire de disposer des outils suivants :

- Python 3.13.7.
- Git.
- Visual Studio Code ou un autre éditeur de code.
- Android Studio pour le développement mobile.
- Un terminal PowerShell sous Windows.

SQLite est utilisé comme base de données et ne nécessite pas l'installation d'un serveur de base de données externe.

## 2. Récupération du projet

Cloner le dépôt GitHub de l'équipe :

```bash
git clone URL_DU_DEPOT
cd hotel-booking
```

Remplacer URL_DU_DEPOT par l'adresse réelle du dépôt GitHub.

## 3. Configuration de l'environnement Python

### 3.1. Vérification de Python

```powershell
python --version
```

La version utilisée pendant le développement est Python 3.13.7.

### 3.2. Création de l'environnement virtuel

```powershell
python -m venv .venv
```

L'environnement virtuel permet d'isoler les dépendances du projet.

### 3.3. Activation de l'environnement

```powershell
.\.venv\Scripts\Activate.ps1
```

En cas de restriction PowerShell :

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy RemoteSigned
.\.venv\Scripts\Activate.ps1
```

### 3.4. Installation des dépendances Machine Learning

```powershell
python -m pip install -r requirements.txt
```

## 4. Dépendances Machine Learning

| Bibliothèque | Version | Utilisation |
|---|---|---|
| NumPy | 2.5.5 | Calcul numérique |
| Pandas | 3.1.2 | Manipulation des données |
| SciPy | 1.18.1 | Calcul scientifique |
| Matplotlib | 3.11.2 | Visualisation |
| Seaborn | 0.13.2 | Visualisation statistique |
| Scikit-learn | 1.8.0 | Machine Learning |
| Joblib | 1.6.0 | Sauvegarde des modèles |
| PyYAML | 6.0.5 | Configuration |
| Jupyter | 1.1.1 | Notebooks |
| IPykernel | 7.4.0 | Exécution des notebooks |
| Pytest | 9.2.0 | Tests automatisés |
| XGBoost | 3.4.1 | Classification |

Ces versions correspondent au fichier requirements.txt du projet.

## 5. Dépendances du backend

Le backend utilise notamment :

- Django.
- Django REST Framework.
- Simple JWT.
- Django CORS Headers.
- DRF Spectacular.

Si aucun fichier de dépendances spécifique au backend n'est disponible, les bibliothèques principales peuvent être installées avec :

```powershell
python -m pip install django djangorestframework djangorestframework-simplejwt django-cors-headers drf-spectacular
```

Les versions exactes du backend devront être confirmées et fixées pour garantir une installation reproductible.

## 6. Configuration des variables d'environnement

Depuis la racine du projet :

```powershell
if (-not (Test-Path .env)) {
    Copy-Item .env.example .env
}
```

Configurer la variable suivante dans le fichier .env :

```text
DJANGO_SECRET_KEY=your-secret-key
```

Remplacer la valeur d'exemple par une clé secrète personnelle.

Le fichier .env ne doit pas être publié sur GitHub.

## 7. Préparation des datasets

Placer les fichiers suivants dans data/raw/ :

```text
data/raw/
├── hotel_bookings.csv
├── meteo-faro.csv
└── meteo-Lisbon.csv
```

Les données intermédiaires sont conservées dans data/interim/.

Les données préparées sont conservées dans data/processed/.

## 8. Exécution des notebooks

Depuis la racine du projet :

```powershell
python -m jupyter notebook
```

Ouvrir le dossier notebooks/ et exécuter les notebooks selon leur ordre numérique.

Les notebooks permettent de réaliser l'intégration des données, l'analyse exploratoire, le preprocessing, l'entraînement et l'évaluation des modèles.

Les notebooks nécessitant des modèles encore indisponibles doivent être exécutés après leur entraînement.

## 9. Préparation des modèles

Les fichiers nécessaires à la prédiction sont placés dans models/.

```text
models/
├── preprocessor.joblib
├── preprocessing_metadata.joblib
├── logistic_regression.joblib
├── decision_tree.joblib
├── random_forest.joblib
└── knn.joblib
```

Les modèles SVM, Gradient Boosting et XGBoost devront également être ajoutés après leur entraînement et leur validation.

Le preprocessor et les modèles doivent être compatibles entre eux.

## 10. Configuration du backend Django

```powershell
cd backend
python manage.py check
python manage.py migrate
```

La commande migrate permet de créer ou de mettre à jour les tables de la base de données.

### Création d'un administrateur Django

```powershell
python manage.py createsuperuser
```

Cette commande crée un compte d'administration Django. Elle ne garantit pas automatiquement l'attribution du rôle métier manager.

## 11. Démarrage du backend

```powershell
python manage.py runserver
```

| Service | Adresse |
|---|---|
| Serveur Django | http://127.0.0.1:8000/ |
| Administration | http://127.0.0.1:8000/admin/ |
| Swagger | http://127.0.0.1:8000/api/docs/ |
| Schéma OpenAPI | http://127.0.0.1:8000/api/schema/ |

## 12. Configuration Android

Ouvrir le dossier du projet Android avec Android Studio.

Synchroniser les dépendances Gradle et vérifier la configuration du SDK.

Pour un émulateur Android standard, démarrer Django avec :

```powershell
python manage.py runserver 0.0.0.0:8000
```

L'adresse généralement utilisée par l'émulateur pour accéder au serveur de la machine hôte est :

```text
http://10.0.2.2:8000/
```

Pour un téléphone physique, utiliser l'adresse IPv4 locale de l'ordinateur.

La configuration réseau, ALLOWED_HOSTS et les autorisations Android doivent être adaptées à l'environnement de développement.

## 13. Exécution des tests

### Machine Learning

Depuis la racine du projet :

```powershell
python -m pytest tests -v
```

### Backend Django

```powershell
cd backend
python manage.py test -v 2
```

## 14. Arrêt des services

Pour arrêter Django ou Jupyter Notebook :

```text
Ctrl + C
```

Pour désactiver l'environnement virtuel :

```powershell
deactivate
```

