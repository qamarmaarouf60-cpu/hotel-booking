import pandas as pd
import pytest

from src.hotel_ml.features import (
    construire_features,
    separer_cible,
    METEO_COLS
)


@pytest.fixture
def donnees_test():

    return pd.DataFrame({
        "hotel": ["City Hotel", "Resort Hotel"],
        "arrival_date": pd.to_datetime([
            "2017-08-01",
            "2017-08-06"
        ]),
        "lead_time": [100, 50],
        "is_canceled": [0, 1],
        "reservation_status": ["Check-Out", "Canceled"],
        "reservation_status_date": [
            "2017-08-03",
            "2017-07-20"
        ],
        "assigned_room_type": ["A", "B"],
        "booking_changes": [0, 1],
        "days_in_waiting_list": [0, 5],
        "city": ["Lisbon", "Faro"],
        "temp_mean": [25.0, 28.0],
        "temp_min": [20.0, 23.0],
        "temp_max": [30.0, 33.0],
        "precip_sum": [0.0, 1.0],
        "wind_mean": [12.0, 15.0],
        "wind_max": [20.0, 25.0],
        "cloud_mean": [30.0, 40.0]
    })


def test_suppression_colonnes(donnees_test):

    resultat = construire_features(donnees_test)

    colonnes_supprimees = [
        "reservation_status",
        "reservation_status_date",
        "assigned_room_type",
        "booking_changes",
        "days_in_waiting_list",
        "city",
        "arrival_date"
    ]

    for colonne in colonnes_supprimees:

        assert colonne not in resultat.columns


def test_creation_variables_temporelles(donnees_test):

    resultat = construire_features(donnees_test)

    assert "arrival_month" in resultat.columns

    assert "arrival_dayofweek" in resultat.columns

    assert resultat["arrival_month"].tolist() == [8, 8]

    assert resultat["arrival_dayofweek"].tolist() == [1, 6]


def test_conservation_variables_meteo(donnees_test):

    resultat = construire_features(donnees_test)

    for colonne in METEO_COLS:

        assert colonne in resultat.columns


def test_separation_cible(donnees_test):

    resultat = construire_features(donnees_test)

    X, y = separer_cible(resultat)

    assert "is_canceled" not in X.columns

    assert y.name == "is_canceled"

    assert y.tolist() == [0, 1]

    assert len(X) == len(y)

    assert X.index.equals(y.index)


def test_conservation_nombre_lignes(donnees_test):

    resultat = construire_features(donnees_test)

    assert len(resultat) == len(donnees_test)


def test_conservation_donnees_originales(donnees_test):

    original = donnees_test.copy(deep=True)

    construire_features(donnees_test)

    pd.testing.assert_frame_equal(
        donnees_test,
        original
    )