import argparse
import json
import joblib
import pandas as pd
import numpy as np

from .config import (

    MODELS_DIR,

    PROCESSED_DIR,

    PREPROCESSOR_PATH

)

from .algorithms import obtenir_modeles


def charger_modele(nom_modele="logistic_regression"):

    chemin = MODELS_DIR / f"{nom_modele}.joblib"

    if not chemin.exists():

        raise FileNotFoundError(
            f"Modele introuvable : {chemin}"
        )

    return joblib.load(chemin)


def charger_preprocessor():

    if not PREPROCESSOR_PATH.exists():

        raise FileNotFoundError(
            f"Preprocessor introuvable : {PREPROCESSOR_PATH}"
        )

    return joblib.load(PREPROCESSOR_PATH)


def preparer_reservation(
    reservation,
    preprocessor
):

    # Conversion en DataFrame

    if isinstance(reservation, dict):

        df = pd.DataFrame([reservation])

    elif isinstance(reservation, pd.DataFrame):

        df = reservation.copy()

    else:

        raise TypeError(
            "La reservation doit etre un dictionnaire "
            "ou un DataFrame."
        )

    # Verification des colonnes attendues

    colonnes_attendues = list(
        preprocessor.feature_names_in_
    )

    colonnes_manquantes = [

        c for c in colonnes_attendues

        if c not in df.columns

    ]

    if colonnes_manquantes:

        raise ValueError(
            f"Colonnes manquantes : {colonnes_manquantes}"
        )

    # Respect de l'ordre des variables

    df = df[colonnes_attendues].copy()

    # Correction des types

    df["children"] = (
        df["children"].fillna(0).astype(int)
    )

    df["country"] = (
        df["country"].fillna("Unknown")
    )

    for col in ["agent", "company"]:

        df[col] = (

            pd.to_numeric(
                df[col],
                errors="raise"
            )

            .fillna(0)

            .astype(int)

            .astype(str)

        )

    # Verification des valeurs manquantes

    if df.isna().any().any():

        raise ValueError(
            "La reservation contient des valeurs manquantes."
        )

    # Transformation avec le preprocessor existant

    donnees_transformees = preprocessor.transform(
        df
    )

    feature_names = (
        preprocessor.get_feature_names_out()
    )

    df_final = pd.DataFrame(

        donnees_transformees,

        columns=feature_names,

        index=df.index

    )

    return df_final


def determiner_risque(probabilite):

    if probabilite < 0.30:

        return "Faible"

    elif probabilite < 0.70:

        return "Moyen"

    else:

        return "Eleve"


def predire_reservation(

    reservation,

    nom_modele="logistic_regression"

):

    # Chargement du modele et du preprocessor

    model = charger_modele(
        nom_modele
    )

    preprocessor = charger_preprocessor()

    # Preparation de la reservation

    X = preparer_reservation(

        reservation,

        preprocessor

    )

    if len(X) != 1:

        raise ValueError(
            "Une seule reservation est attendue."
        )

    # Verification de la compatibilite du modele

    if hasattr(model, "feature_names_in_"):

        if list(X.columns) != list(model.feature_names_in_):

            raise ValueError(
                "Les variables ne correspondent pas au modele."
            )

    if X.shape[1] != model.n_features_in_:

        raise ValueError(
            "Nombre de variables incompatible."
        )

    # Verification de la prediction probabiliste

    if not hasattr(model, "predict_proba"):

        raise ValueError(
            f"Le modele {nom_modele} ne permet pas "
            "de calculer des probabilites."
        )

    if 1 not in model.classes_:

        raise ValueError(
            "La classe Annulee est absente du modele."
        )

    # Prediction de la classe

    prediction = int(
        model.predict(X)[0]
    )

    # Probabilite d'annulation

    indice_annulation = list(
        model.classes_
    ).index(1)

    probabilite = float(

        model.predict_proba(X)[0][indice_annulation]

    )

    # Construction du resultat

    resultat = {

        "modele": nom_modele,

        "prediction": prediction,

        "statut": (

            "Annulation probable"

            if prediction == 1

            else "Reservation probablement maintenue"

        ),

        "probabilite_annulation": round(
            probabilite,
            4
        ),

        "pourcentage_annulation": round(
            probabilite * 100,
            2
        ),

        "niveau_risque": determiner_risque(
            probabilite
        )

    }

    return resultat


def main():

    # Selection du modele depuis le terminal

    parser = argparse.ArgumentParser(

        description="Prediction Smart-Booking"

    )

    parser.add_argument(

        "--modele",

        choices=obtenir_modeles(),

        default="logistic_regression",

        help="Nom du modele a utiliser"

    )

    args = parser.parse_args()

    # Chargement des donnees de test

    X_test_raw = pd.read_csv(

        PROCESSED_DIR / "X_test_raw.csv"

    )

    X_test = pd.read_csv(

        PROCESSED_DIR / "X_test.csv"

    )

    y_test = pd.read_csv(

        PROCESSED_DIR / "y_test.csv"

    ).squeeze("columns")

    # Verification du preprocessor sauvegarde

    preprocessor = charger_preprocessor()

    X_verification = preparer_reservation(

        X_test_raw.head(10),

        preprocessor

    )

    compatible = (

        X_verification.columns.equals(
            X_test.columns
        )

        and np.allclose(

            X_verification.to_numpy(),

            X_test.head(10).to_numpy(),

            rtol=1e-7,

            atol=1e-9

        )

    )

    print(
        "Preprocessor compatible :",
        compatible
    )

    if not compatible:

        raise ValueError(
            "Le preprocessor ne reproduit pas "
            "les donnees de test."
        )

    # Selection de la premiere reservation

    reservation = X_test_raw.iloc[[0]]

    print("\n=== Reservation de test ===")

    print(
        reservation.to_string(index=False)
    )

    # Prediction

    resultat = predire_reservation(

        reservation,

        nom_modele=args.modele

    )

    print("\n=== Resultat de la prediction ===")

    print(

        json.dumps(

            resultat,

            indent=4,

            ensure_ascii=False

        )

    )

    # Comparaison avec la valeur reelle

    print(
        "\nValeur reelle :",
        int(y_test.iloc[0])
    )

    print(
        "\nPrediction executee avec succes."
    )


if __name__ == "__main__":

    main()