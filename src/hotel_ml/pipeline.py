import argparse
import pandas as pd

from time import perf_counter

from .config import ROOT_DIR, load_params

from .integration import integrer_datasets

from .cleaning import nettoyer_donnees

from .features import (
    construire_features,
    separer_cible
)

from .preprocessing import (
    preparer_donnees,
    verifier_compatibilite
)

from .algorithms.logistic_regression import (
    creer_modele
)

from .train import entrainer_modele

from .evaluation import evaluer_modele


def afficher_etape(numero, titre):

    print("\n" + "=" * 60)
    print(f"ETAPE {numero} : {titre}")
    print("=" * 60)


def charger_dataset(mode="reference"):

    if mode == "reference":

        params = load_params()["data"]

        chemin = ROOT_DIR / params["integrated"]

        if not chemin.exists():

            raise FileNotFoundError(
                f"Dataset de reference introuvable : {chemin}"
            )

        df = pd.read_csv(
            chemin,
            parse_dates=["time"]
        )

        print("Dataset de reference charge.")

        print("Dimensions :", df.shape)

        return df

    elif mode == "integration":

        print("Nouvelle integration des datasets.")

        return integrer_datasets()

    else:

        raise ValueError(
            f"Mode inconnu : {mode}"
        )


def executer_pipeline(mode="reference"):

    debut = perf_counter()

    print("\n" + "=" * 60)
    print("SMART-BOOKING - MACHINE LEARNING PIPELINE")
    print("=" * 60)

    print("Mode :", mode)

    # ETAPE 1 : Chargement des donnees

    afficher_etape(1, "Chargement des donnees")

    df = charger_dataset(mode)

    # ETAPE 2 : Nettoyage

    afficher_etape(2, "Nettoyage des donnees")

    df = nettoyer_donnees(df)

    # ETAPE 3 : Feature Engineering

    afficher_etape(3, "Feature Engineering")

    df = construire_features(df)

    X, y = separer_cible(df)

    # ETAPE 4 : Pretraitement

    afficher_etape(4, "Pretraitement des donnees")

    (
        X_train,
        X_test,
        y_train,
        y_test,
        preprocessor,
        metadata
    ) = preparer_donnees(
        X,
        y,
        sauvegarder=False
    )

    # ETAPE 5 : Verification de compatibilite

    afficher_etape(5, "Verification de compatibilite")

    compatible = verifier_compatibilite(
        X_train,
        X_test,
        y_train,
        y_test
    )

    if not compatible:

        if mode == "reference":

            raise ValueError(
                "Les datasets generes ne correspondent "
                "pas aux datasets de reference."
            )

        print(
            "\nATTENTION : des differences existent "
            "avec les datasets de reference."
        )

        print(
            "Cette execution est une experimentation "
            "independante."
        )

    else:

        print("Tous les datasets sont compatibles.")

    # ETAPE 6 : Entrainement

    afficher_etape(6, "Entrainement du modele")

    nom_modele = "logistic_regression"

    model = creer_modele()

    model = entrainer_modele(
        model,
        X_train,
        y_train
    )

    # ETAPE 7 : Evaluation

    afficher_etape(7, "Evaluation du modele")

    metriques_train = evaluer_modele(
        model,
        X_train,
        y_train,
        dataset="Train"
    )

    metriques_test = evaluer_modele(
        model,
        X_test,
        y_test,
        dataset="Test"
    )

    # Temps total

    duree = perf_counter() - debut

    # Resume final

    print("\n" + "=" * 60)
    print("RESUME FINAL DU PIPELINE")
    print("=" * 60)

    print("Mode :", mode)

    print("Modele :", nom_modele)

    print("Nombre de reservations :", len(df))

    print("Dimensions Train :", X_train.shape)

    print("Dimensions Test :", X_test.shape)

    print("Nombre de variables :", X_train.shape[1])

    print("Compatibilite :", compatible)

    print("\nPerformances sur Test :")

    for nom, valeur in metriques_test.items():

        print(f"{nom} : {valeur * 100:.2f} %")

    print(f"\nTemps total : {duree:.2f} secondes")

    print("Aucun fichier existant n'a ete modifie.")

    print("\nPipeline execute avec succes.")

    return {
        "mode": mode,
        "compatible": compatible,
        "nom_modele": nom_modele,
        "model": model,
        "preprocessor": preprocessor,
        "metadata": metadata,
        "metriques_train": metriques_train,
        "metriques_test": metriques_test,
        "duree_secondes": duree
    }


def main():

    parser = argparse.ArgumentParser(
        description="Pipeline ML Smart-Booking"
    )

    parser.add_argument(
        "--mode",
        choices=["reference", "integration"],
        default="reference",
        help="Mode de chargement des donnees"
    )

    args = parser.parse_args()

    executer_pipeline(mode=args.mode)


if __name__ == "__main__":
    main()