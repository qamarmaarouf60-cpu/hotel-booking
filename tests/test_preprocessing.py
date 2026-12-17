import numpy as np
import pandas as pd
import pytest

from src.hotel_ml.preprocessing import (
    diviser_dataset,
    supprimer_variables_redondantes,
    calculer_bornes,
    identifier_variables,
    creer_preprocessor
)


@pytest.fixture
def donnees_test():

    return pd.DataFrame({
        "lead_time": [10, 20, 30, 40, 50, 60, 70, 80, 90, 100],
        "adr": [50, 60, 70, 80, 90, 100, 110, 120, 130, 140],
        "stays_in_weekend_nights": [0, 1] * 5,
        "stays_in_week_nights": [2, 3] * 5,
        "adults": [1, 2] * 5,
        "children": [0, 1] * 5,
        "hotel": ["City Hotel", "Resort Hotel"] * 5,
        "meal": ["BB", "HB"] * 5,
        "is_repeated_guest": [0, 1] * 5,
        "temp_mean": [25.0] * 10,
        "temp_min": [20.0] * 10,
        "temp_max": [30.0] * 10,
        "wind_mean": [15.0] * 10,
        "wind_max": [25.0] * 10
    })


def test_division_train_test(donnees_test):

    y = pd.Series([0, 1] * 5, name="is_canceled")

    X_train, X_test, y_train, y_test = diviser_dataset(
        donnees_test, y
    )

    assert len(X_train) == 8

    assert len(X_test) == 2

    assert len(y_train) == 8

    assert len(y_test) == 2

    assert set(X_train.index).isdisjoint(X_test.index)

    assert X_train.index.equals(y_train.index)

    assert X_test.index.equals(y_test.index)


def test_stratification(donnees_test):

    y = pd.Series([0, 1] * 5, name="is_canceled")

    X_train, X_test, y_train, y_test = diviser_dataset(
        donnees_test, y
    )

    assert y_train.mean() == pytest.approx(0.5)

    assert y_test.mean() == pytest.approx(0.5)


def test_suppression_variables_redondantes(donnees_test):

    X_train, X_test, variables = supprimer_variables_redondantes(
        donnees_test.copy(),
        donnees_test.copy()
    )

    for colonne in ["temp_mean", "temp_min", "wind_max"]:

        assert colonne not in X_train.columns

        assert colonne not in X_test.columns

        assert colonne in variables

    assert "temp_max" in X_train.columns

    assert "wind_mean" in X_train.columns


def test_calcul_bornes(donnees_test):

    bornes = calculer_bornes(donnees_test)

    colonnes = [
        "lead_time",
        "adr",
        "stays_in_weekend_nights",
        "stays_in_week_nights",
        "adults",
        "children"
    ]

    for colonne in colonnes:

        assert colonne in bornes

        borne_inf, borne_sup = bornes[colonne]

        assert borne_inf <= borne_sup


def test_identification_variables(donnees_test):

    num_cols, cat_cols, bin_cols = identifier_variables(
        donnees_test
    )

    assert "lead_time" in num_cols

    assert "adr" in num_cols

    assert "hotel" in cat_cols

    assert "meal" in cat_cols

    assert "is_repeated_guest" in bin_cols

    assert len(num_cols + cat_cols + bin_cols) == (
        len(donnees_test.columns)
    )

    assert set(num_cols).isdisjoint(cat_cols)

    assert set(num_cols).isdisjoint(bin_cols)

    assert set(cat_cols).isdisjoint(bin_cols)


def test_standardisation(donnees_test):

    num_cols, cat_cols, bin_cols = identifier_variables(
        donnees_test
    )

    bornes = calculer_bornes(donnees_test)

    preprocessor = creer_preprocessor(
        num_cols,
        cat_cols,
        bin_cols,
        bornes
    )

    resultat = preprocessor.fit_transform(donnees_test)

    assert resultat.shape[0] == len(donnees_test)

    assert np.isfinite(resultat).all()

    index = num_cols.index("lead_time")

    assert np.mean(resultat[:, index]) == pytest.approx(
        0.0, abs=1e-7
    )

    assert np.std(resultat[:, index]) == pytest.approx(
        1.0, abs=1e-7
    )


def test_one_hot_encoding(donnees_test):

    num_cols, cat_cols, bin_cols = identifier_variables(
        donnees_test
    )

    bornes = calculer_bornes(donnees_test)

    preprocessor = creer_preprocessor(
        num_cols,
        cat_cols,
        bin_cols,
        bornes
    )

    preprocessor.fit(donnees_test)

    colonnes = preprocessor.get_feature_names_out()

    assert "cat__hotel_City Hotel" in colonnes

    assert "cat__hotel_Resort Hotel" in colonnes

    assert "cat__meal_BB" in colonnes

    assert "cat__meal_HB" in colonnes

    assert "bin__is_repeated_guest" in colonnes


def test_categorie_inconnue(donnees_test):

    num_cols, cat_cols, bin_cols = identifier_variables(
        donnees_test
    )

    bornes = calculer_bornes(donnees_test)

    preprocessor = creer_preprocessor(
        num_cols,
        cat_cols,
        bin_cols,
        bornes
    )

    train = preprocessor.fit_transform(donnees_test)

    nouvelle_reservation = donnees_test.iloc[[0]].copy()

    nouvelle_reservation["meal"] = "FB"

    resultat = preprocessor.transform(
        nouvelle_reservation
    )

    assert resultat.shape[0] == 1

    assert resultat.shape[1] == train.shape[1]

    assert np.isfinite(resultat).all()