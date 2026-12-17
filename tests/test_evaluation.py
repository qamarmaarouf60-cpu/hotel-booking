import numpy as np
import pytest

from src.hotel_ml.evaluation import (
    calculer_metriques,
    afficher_metriques,
    evaluer_modele
)


@pytest.fixture
def predictions_test():

    y_true = np.array([0, 0, 0, 1, 1, 1])

    y_pred = np.array([0, 0, 1, 1, 1, 0])

    return y_true, y_pred


def test_calcul_metriques(predictions_test):

    y_true, y_pred = predictions_test

    metriques = calculer_metriques(y_true, y_pred)

    assert metriques["accuracy"] == pytest.approx(4 / 6)

    assert metriques["precision"] == pytest.approx(2 / 3)

    assert metriques["recall"] == pytest.approx(2 / 3)

    assert metriques["f1_score"] == pytest.approx(2 / 3)


def test_predictions_parfaites():

    y_true = np.array([0, 1, 0, 1])

    y_pred = np.array([0, 1, 0, 1])

    metriques = calculer_metriques(y_true, y_pred)

    for valeur in metriques.values():

        assert valeur == pytest.approx(1.0)


def test_predictions_incorrectes():

    y_true = np.array([0, 1, 0, 1])

    y_pred = np.array([1, 0, 1, 0])

    metriques = calculer_metriques(y_true, y_pred)

    for valeur in metriques.values():

        assert valeur == pytest.approx(0.0)


def test_aucune_annulation_predite():

    y_true = np.array([0, 0, 1, 1])

    y_pred = np.array([0, 0, 0, 0])

    metriques = calculer_metriques(y_true, y_pred)

    assert metriques["accuracy"] == pytest.approx(0.5)

    assert metriques["precision"] == pytest.approx(0.0)

    assert metriques["recall"] == pytest.approx(0.0)

    assert metriques["f1_score"] == pytest.approx(0.0)


def test_affichage_metriques(predictions_test, capsys):

    y_true, y_pred = predictions_test

    metriques = calculer_metriques(y_true, y_pred)

    afficher_metriques(metriques, "Test")

    sortie = capsys.readouterr().out

    assert "accuracy" in sortie

    assert "precision" in sortie

    assert "recall" in sortie

    assert "f1_score" in sortie


def test_evaluer_modele(predictions_test):

    y_true, y_pred = predictions_test

    class ModeleFictif:

        def predict(self, X):

            return y_pred

    model = ModeleFictif()

    X = np.zeros((6, 2))

    metriques = evaluer_modele(
        model,
        X,
        y_true,
        dataset="Test"
    )

    assert metriques["accuracy"] == pytest.approx(4 / 6)

    assert metriques["precision"] == pytest.approx(2 / 3)

    assert metriques["recall"] == pytest.approx(2 / 3)

    assert metriques["f1_score"] == pytest.approx(2 / 3)