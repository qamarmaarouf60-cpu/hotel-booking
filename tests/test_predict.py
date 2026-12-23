import numpy as np
import pandas as pd
import pytest

from sklearn.compose import ColumnTransformer
from sklearn.preprocessing import StandardScaler, OneHotEncoder
from sklearn.ensemble import GradientBoostingClassifier

from src.hotel_ml import predict
from src.hotel_ml.predict import (
    determiner_risque,
    preparer_reservation,
    predire_reservation
)


@pytest.fixture
def donnees_test():

    return pd.DataFrame({
        "lead_time": [10, 20, 100, 200],
        "children": [0, 1, 0, 2],
        "country": ["PRT", "FRA", "Unknown", "PRT"],
        "agent": ["0", "9", "9", "15"],
        "company": ["0", "0", "15", "0"]
    })


@pytest.fixture
def preprocessor(donnees_test):

    preprocessor = ColumnTransformer([
        (
            "num",
            StandardScaler(),
            ["lead_time", "children"]
        ),
        (
            "cat",
            OneHotEncoder(
                handle_unknown="ignore",
                sparse_output=False
            ),
            ["country", "agent", "company"]
        )
    ])

    preprocessor.fit(donnees_test)

    return preprocessor


@pytest.fixture
def reservation():

    return {
        "lead_time": 100,
        "children": 1,
        "country": "PRT",
        "agent": 9,
        "company": 0
    }


def test_risque_faible():

    assert determiner_risque(0.10) == "Faible"

    assert determiner_risque(0.29) == "Faible"


def test_risque_moyen():

    assert determiner_risque(0.30) == "Moyen"

    assert determiner_risque(0.50) == "Moyen"

    assert determiner_risque(0.69) == "Moyen"


def test_risque_eleve():

    assert determiner_risque(0.70) in [
        "Eleve", "Élevé"
    ]

    assert determiner_risque(0.95) in [
        "Eleve", "Élevé"
    ]


def test_preparation_reservation(
    reservation,
    preprocessor
):

    resultat = preparer_reservation(
        reservation,
        preprocessor
    )

    assert isinstance(resultat, pd.DataFrame)

    assert resultat.shape[0] == 1

    assert resultat.shape[1] == len(
        preprocessor.get_feature_names_out()
    )

    assert np.isfinite(resultat.to_numpy()).all()


def test_valeurs_manquantes(
    reservation,
    preprocessor
):

    reservation["children"] = None

    reservation["country"] = None

    reservation["agent"] = None

    reservation["company"] = None

    resultat = preparer_reservation(
        reservation,
        preprocessor
    )

    assert resultat.isna().sum().sum() == 0

    assert np.isfinite(resultat.to_numpy()).all()


def test_colonne_obligatoire_absente(
    reservation,
    preprocessor
):

    del reservation["lead_time"]

    with pytest.raises(ValueError):

        preparer_reservation(
            reservation,
            preprocessor
        )


def test_ordre_colonnes(
    reservation,
    preprocessor
):

    reservation_inverse = dict(
        reversed(list(reservation.items()))
    )

    resultat1 = preparer_reservation(
        reservation,
        preprocessor
    )

    resultat2 = preparer_reservation(
        reservation_inverse,
        preprocessor
    )

    pd.testing.assert_frame_equal(
        resultat1,
        resultat2
    )


def test_prediction_complete(
    donnees_test,
    reservation,
    preprocessor,
    monkeypatch
):

    X = pd.DataFrame(
        preprocessor.transform(donnees_test),
        columns=preprocessor.get_feature_names_out()
    )

    y = np.array([0, 0, 1, 1])

    # Creation d'un modele temporaire pour le test

    model = GradientBoostingClassifier(
        random_state=42
    )

    model.fit(X, y)

    # Verification du modele selectionne

    def charger_modele_test(nom_modele):

        assert nom_modele == "gradient_boosting"

        return model

    monkeypatch.setattr(
        predict,
        "charger_modele",
        charger_modele_test
    )

    monkeypatch.setattr(
        predict,
        "charger_preprocessor",
        lambda *args, **kwargs: preprocessor
    )

    # Prediction avec le modele par defaut

    resultat = predire_reservation(reservation)

    assert isinstance(resultat, dict)

    assert resultat["modele"] == "gradient_boosting"

    assert resultat["prediction"] in [0, 1]

    assert 0 <= resultat["probabilite_annulation"] <= 1

    assert 0 <= resultat["pourcentage_annulation"] <= 100

    assert resultat["niveau_risque"] in [
        "Faible",
        "Moyen",
        "Eleve",
        "Élevé"
    ]

    assert "statut" in resultat