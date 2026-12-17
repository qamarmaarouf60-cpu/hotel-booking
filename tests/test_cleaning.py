import pandas as pd
import pytest

from src.hotel_ml.cleaning import nettoyer_donnees


@pytest.fixture
def donnees_test():

    return pd.DataFrame({
        "time": [
            "2017-08-01",
            "2017-08-01",
            "2017-08-02"
        ],
        "hotel": [
            "City Hotel",
            "City Hotel",
            "Resort Hotel"
        ],
        "children": [1.0, 1.0, None],
        "agent": [9.0, 9.0, None],
        "company": [None, None, 15.0],
        "country": ["PRT", "PRT", None],
        "is_canceled": [0, 0, 1]
    })


def test_suppression_doublons(donnees_test):

    resultat = nettoyer_donnees(donnees_test)

    assert len(resultat) == 2

    assert resultat.duplicated().sum() == 0


def test_valeurs_manquantes(donnees_test):

    resultat = nettoyer_donnees(donnees_test)

    assert resultat.isna().sum().sum() == 0

    assert resultat.iloc[1]["children"] == 0

    assert resultat.iloc[1]["agent"] == "0"

    assert resultat.iloc[0]["company"] == "0"

    assert resultat.iloc[1]["country"] == "Unknown"


def test_conversion_types(donnees_test):

    resultat = nettoyer_donnees(donnees_test)

    assert pd.api.types.is_integer_dtype(
        resultat["children"]
    )

    assert isinstance(
        resultat.iloc[0]["agent"], str
    )

    assert isinstance(
        resultat.iloc[1]["company"], str
    )


def test_conversion_date(donnees_test):

    resultat = nettoyer_donnees(donnees_test)

    assert "arrival_date" in resultat.columns

    assert "time" not in resultat.columns

    assert pd.api.types.is_datetime64_any_dtype(
        resultat["arrival_date"]
    )

    assert resultat.iloc[0]["arrival_date"] == (
        pd.Timestamp("2017-08-01")
    )


def test_conservation_donnees_originales(donnees_test):

    original = donnees_test.copy(deep=True)

    nettoyer_donnees(donnees_test)

    pd.testing.assert_frame_equal(
        donnees_test,
        original
    )