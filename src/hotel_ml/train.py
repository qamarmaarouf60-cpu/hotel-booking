import argparse
import pandas as pd
import joblib

from .config import (
    X_TRAIN_PATH,
    X_TEST_PATH,
    Y_TRAIN_PATH,
    Y_TEST_PATH,
    MODELS_DIR
)

from .algorithms import (
    creer_modele as creer_modele_par_nom,
    obtenir_modeles
)

from .evaluation import evaluer_modele


def creer_modele(
    nom_modele="logistic_regression",
    **parametres
):

    return creer_modele_par_nom(
        nom_modele,
        **parametres
    )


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

    # Verification des dimensions

    assert len(X_train) == len(y_train)

    assert len(X_test) == len(y_test)

    assert X_train.columns.equals(
        X_test.columns
    )

    print("Donnees chargees avec succes.")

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

    print("\nEntrainement du modele...")

    model.fit(
        X_train,
        y_train
    )

    print("Entrainement termine.")

    return model


def sauvegarder_modele(
    model,
    metriques,
    nom_modele,
    ecraser=False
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

    # Protection des fichiers existants

    if not ecraser:

        if model_path.exists() or metrics_path.exists():

            raise FileExistsError(
                f"Des fichiers existent deja pour {nom_modele}. "
                "Utilisez --ecraser pour autoriser leur remplacement."
            )

    joblib.dump(
        model,
        model_path
    )

    joblib.dump(
        metriques,
        metrics_path
    )

    print("\nModele sauvegarde :", model_path)

    print("Metriques sauvegardees :", metrics_path)


def executer_entrainement(
    model,
    nom_modele,
    sauvegarder=False,
    ecraser=False
):

    print(f"\n=== {nom_modele} ===")

    # Chargement des donnees

    X_train, X_test, y_train, y_test = (
        charger_donnees()
    )

    # Entrainement

    model = entrainer_modele(
        model,
        X_train,
        y_train
    )

    # Evaluation sur Train

    metriques_train = evaluer_modele(
        model,
        X_train,
        y_train,
        dataset="Train"
    )

    # Evaluation sur Test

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
            nom_modele,
            ecraser=ecraser
        )

    else:

        print(
            "\nAucun fichier existant "
            "n'a ete modifie."
        )

    return (
        model,
        metriques_train,
        metriques_test
    )


def main():

    parser = argparse.ArgumentParser(
        description="Entrainement des modeles Smart-Booking"
    )

    parser.add_argument(
        "--modele",
        choices=obtenir_modeles(),
        default="logistic_regression",
        help="Nom du modele a entrainer"
    )

    parser.add_argument(
        "--sauvegarder",
        action="store_true",
        help="Sauvegarder le modele et les metriques"
    )

    parser.add_argument(
        "--ecraser",
        action="store_true",
        help="Autoriser le remplacement des fichiers existants"
    )

    args = parser.parse_args()

    if args.ecraser and not args.sauvegarder:

        parser.error(
            "--ecraser necessite --sauvegarder"
        )

    model = creer_modele(
        args.modele
    )

    executer_entrainement(
        model=model,
        nom_modele=args.modele,
        sauvegarder=args.sauvegarder,
        ecraser=args.ecraser
    )

    print(
        "\nEntrainement et evaluation reussis."
    )


if __name__ == "__main__":

    main()