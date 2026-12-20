import sys
from pathlib import Path

from .models import Prediction


# Chemin vers la racine du projet

ROOT_DIR = Path(__file__).resolve().parents[3]

SRC_DIR = ROOT_DIR / "src"

MODELS_DIR = ROOT_DIR / "models"


# Permettre a Django d'importer hotel_ml

if str(SRC_DIR) not in sys.path:

    sys.path.insert(0, str(SRC_DIR))


# Modeles disponibles pour le moment

MODELES_ACTIFS = ["logistic_regression"]


def obtenir_modeles_disponibles():

    modeles = []

    preprocessor_disponible = (
        MODELS_DIR / "preprocessor.joblib"
    ).exists()

    for nom, label in Prediction.MODEL_CHOICES:

        chemin = MODELS_DIR / f"{nom}.joblib"

        modeles.append({
            "name": nom,
            "label": label,
            "available": (
                chemin.exists()
                and preprocessor_disponible
                and nom in MODELES_ACTIFS
            )
        })

    return modeles


def obtenir_variables_attendues():

    from hotel_ml.predict import charger_preprocessor

    preprocessor = charger_preprocessor()

    return list(preprocessor.feature_names_in_)


def executer_prediction(
    input_data,
    model_name="logistic_regression",
    reservation=None
):

    from hotel_ml.predict import predire_reservation

    if model_name not in MODELES_ACTIFS:

        raise ValueError(
            "Ce modele n'est pas encore disponible."
        )

    # Executer la prediction Machine Learning

    resultat = predire_reservation(
        reservation=input_data,
        nom_modele=model_name
    )

    # Correspondance des niveaux de risque

    niveaux_risque = {
        "Faible": "low",
        "Moyen": "medium",
        "Eleve": "high"
    }

    # Enregistrer le resultat dans SQLite

    prediction = Prediction.objects.create(

        reservation=reservation,

        model_name=resultat["modele"],

        prediction=resultat["prediction"],

        probability=resultat[
            "probabilite_annulation"
        ],

        risk_level=niveaux_risque[
            resultat["niveau_risque"]
        ],

        input_data=input_data
    )

    return prediction