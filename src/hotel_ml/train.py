import pandas as pd
import joblib

from .config import (
    X_TRAIN_PATH,
    X_TEST_PATH,
    Y_TRAIN_PATH,
    Y_TEST_PATH,
    MODELS_DIR
)

from .algorithms.logistic_regression import (
    creer_modele
)

from .evaluation import evaluer_modele


def charger_donnees():

    X_train = pd.read_csv(
        X_TRAIN_PATH
    )

    X_test = pd.read_csv(
        X_TEST_PATH
    )

    y_train = pd.read_csv(
        Y_TRAIN_PATH
    ).squeeze("columns")

    y_test = pd.read_csv(
        Y_TEST_PATH
    ).squeeze("columns")

    # Vérification des dimensions

    assert len(X_train) == len(y_train)
    assert len(X_test) == len(y_test)

    assert X_train.columns.equals(
        X_test.columns
    )

    print("Données chargées avec succès.")

    print("X_train :", X_train.shape)
    print("X_test :", X_test.shape)
    print("y_train :", y_train.shape)
    print("y_test :", y_test.shape)

    return X_train, X_test, y_train, y_test


def entrainer_modele(
    model,
    X_train,
    y_train
):

    print("\nEntraînement du modèle...")

    model.fit(
        X_train,
        y_train
    )

    print("Entraînement terminé.")

    return model


def sauvegarder_modele(
    model,
    metriques,
    nom_modele
):

    MODELS_DIR.mkdir(
        parents=True,
        exist_ok=True
    )

    model_path = (
        MODELS_DIR / f"{nom_modele}.joblib"
    )

    metrics_path = (
        MODELS_DIR /
        f"{nom_modele}_metrics.joblib"
    )

    joblib.dump(
        model,
        model_path
    )

    joblib.dump(
        metriques,
        metrics_path
    )

    print("\nModèle sauvegardé :", model_path)

    print("Métriques sauvegardées :", metrics_path)


def executer_entrainement(
    model,
    nom_modele,
    sauvegarder=False
):

    print(f"\n=== {nom_modele} ===")

    # Chargement des données

    X_train, X_test, y_train, y_test = (
        charger_donnees()
    )

    # Entraînement

    model = entrainer_modele(
        model,
        X_train,
        y_train
    )

    # Évaluation sur Train

    metriques_train = evaluer_modele(
        model,
        X_train,
        y_train,
        dataset="Train"
    )

    # Évaluation sur Test

    metriques_test = evaluer_modele(
        model,
        X_test,
        y_test,
        dataset="Test"
    )

    # Sauvegarde facultative

    if sauvegarder:

        sauvegarder_modele(
            model,
            metriques_test,
            nom_modele
        )

    else:

        print(
            "\nAucun fichier existant "
            "n'a été modifié."
        )

    return (
        model,
        metriques_train,
        metriques_test
    )


def main():

    model = creer_modele()

    executer_entrainement(
        model=model,
        nom_modele="logistic_regression",
        sauvegarder=False
    )

    print("\nEntraînement et évaluation réussis.")


if __name__ == "__main__":
    main()