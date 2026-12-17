from pathlib import Path
import yaml

# Racine du projet
ROOT_DIR = Path(__file__).resolve().parents[2]

# Dossiers des données
DATA_DIR = ROOT_DIR / "data"
RAW_DIR = DATA_DIR / "raw"
INTERIM_DIR = DATA_DIR / "interim"
PROCESSED_DIR = DATA_DIR / "processed"

# Dossiers du projet
MODELS_DIR = ROOT_DIR / "models"
CONFIGS_DIR = ROOT_DIR / "configs"
NOTEBOOKS_DIR = ROOT_DIR / "notebooks"

# Données d'entraînement et de test
X_TRAIN_PATH = PROCESSED_DIR / "X_train.csv"
X_TEST_PATH = PROCESSED_DIR / "X_test.csv"
Y_TRAIN_PATH = PROCESSED_DIR / "y_train.csv"
Y_TEST_PATH = PROCESSED_DIR / "y_test.csv"

# Fichiers de prétraitement
PREPROCESSOR_PATH = MODELS_DIR / "preprocessor.joblib"
METADATA_PATH = MODELS_DIR / "preprocessing_metadata.joblib"

# Paramètres généraux
RANDOM_STATE = 42
TEST_SIZE = 0.2
TARGET_COLUMN = "is_canceled"


def load_params():
    with open(CONFIGS_DIR / "params.yaml", encoding="utf-8") as file:
        return yaml.safe_load(file)