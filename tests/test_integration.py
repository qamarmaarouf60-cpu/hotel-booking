import pandas as pd
import pytest

from src.hotel_ml.integration import (
    preparer_meteo,
    meteo_par_jour,
    HOTEL_VERS_VILLE
)


def test_preparer_meteo():

    df = pd.DataFrame({
        "time": [
            "2017-08-01 08:00:00",
            "2017-08-01 15:00:00",
            "2017-08-02 10:00:00"
        ]
    })

    resultat = preparer_meteo(df)

    assert pd.api.types.is_datetime64_any_dtype(
        resultat["time"]
    )

    assert resultat["time"].tolist() == [
        pd.Timestamp("2017-08-01"),
        pd.Timestamp("2017-08-01"),
        pd.Timestamp("2017-08-02")
    ]

    assert len(resultat) == 3


def test_meteo_par_jour():

    df = pd.DataFrame({
        "time": [
            "2017-08-01 08:00:00",
            "2017-08-01 15:00:00"
        ],
        "temperature_2m (°C)": [20.0, 30.0],
        "precipitation (mm)": [1.0, 2.0],
        "wind_speed_10m (km/h)": [10.0, 20.0],
        "cloud_cover (%)": [40.0, 60.0]
    })

    df = preparer_meteo(df)

    resultat = meteo_par_jour(df, "Lisbon")

    assert len(resultat) == 1

    ligne = resultat.iloc[0]

    assert ligne["temp_mean"] == pytest.approx(25.0)

    assert ligne["temp_min"] == pytest.approx(20.0)

    assert ligne["temp_max"] == pytest.approx(30.0)

    assert ligne["precip_sum"] == pytest.approx(3.0)

    assert ligne["wind_mean"] == pytest.approx(15.0)

    assert ligne["wind_max"] == pytest.approx(20.0)

    assert ligne["cloud_mean"] == pytest.approx(50.0)

    assert ligne["city"] == "Lisbon"


def test_association_hotel_ville():

    assert HOTEL_VERS_VILLE["City Hotel"] == "Lisbon"

    assert HOTEL_VERS_VILLE["Resort Hotel"] == "Faro"