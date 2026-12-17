import pandas as pd
import numpy as np
import joblib

from sklearn.model_selection import train_test_split
from sklearn.compose import ColumnTransformer
from sklearn.preprocessing import (
    StandardScaler,
    OneHotEncoder,
    FunctionTransformer
)
from sklearn.pipeline import Pipeline

from .config import (
    ROOT_DIR,
    PROCESSED_DIR,
    MODELS_DIR,
    load_params
)

from .cleaning import nettoyer_donnees
from .features import construire_features, separer_cible


def diviser_dataset(X, y):

    params = load_params()["preprocessing"]

    return train_test_split(
        X,
        y,
        test_size=params["test_size"],
        random_state=params["random_state"],
        stratify=y
    )


def supprimer_variables_redondantes(X_train, X_test):

    params = load_params()["preprocessing"]

    variables = [
        c for c in params["variables_redondantes"]
        if c in X_train.columns
    ]

    X_train = X_train.drop(columns=variables)
    X_test = X_test.drop(columns=variables)

    return X_train, X_test, variables


def calculer_bornes(X_train):

    params = load_params()["preprocessing"]

    bornes = {}

    for c in params["capping_columns"]:

        q1 = X_train[c].quantile(0.25)
        q3 = X_train[c].quantile(0.75)

        iqr = q3 - q1

        mode_val = X_train[c].mode()[0]
        p99 = X_train[c].quantile(0.99)

        if iqr > 0:

            low = max(q1 - 1.5 * iqr, 0)
            up = q3 + 1.5 * iqr

        elif p99 > mode_val:

            low = X_train[c].min()
            up = p99

        else:

            low = -np.inf
            up = np.inf

        bornes[c] = (low, up)

    return bornes


def identifier_variables(X_train):

    bin_cols = ["is_repeated_guest"]

    cat_cols = [
        "hotel",
        "meal",
        "country",
        "market_segment",
        "distribution_channel",
        "reserved_room_type",
        "deposit_type",
        "customer_type",
        "agent",
        "company",
        "arrival_month",
        "arrival_dayofweek"
    ]

    cat_cols = [
        c for c in cat_cols
        if c in X_train.columns
    ]

    num_cols = [
        c for c in X_train.select_dtypes(
            include="number"
        ).columns
        if c not in cat_cols + bin_cols
    ]

    assert set(num_cols + cat_cols + bin_cols) == set(
        X_train.columns
    )

    assert len(num_cols + cat_cols + bin_cols) == len(
        X_train.columns
    )

    return num_cols, cat_cols, bin_cols


def creer_preprocessor(
    num_cols,
    cat_cols,
    bin_cols,
    bornes
):

    params = load_params()["preprocessing"]

    bornes_inf = [
        bornes.get(c, (-np.inf, np.inf))[0]
        for c in num_cols
    ]

    bornes_sup = [
        bornes.get(c, (-np.inf, np.inf))[1]
        for c in num_cols
    ]

    capping = FunctionTransformer(
        np.clip,
        kw_args={
            "a_min": np.array(bornes_inf),
            "a_max": np.array(bornes_sup)
        },
        validate=True,
        feature_names_out="one-to-one"
    )

    pipeline_num = Pipeline([
        ("capping", capping),
        ("scaler", StandardScaler())
    ])

    preprocessor = ColumnTransformer([

        ("num", pipeline_num, num_cols),

        ("cat", OneHotEncoder(
            handle_unknown="infrequent_if_exist",
            min_frequency=params["min_frequency"],
            sparse_output=False
        ), cat_cols),

        ("bin", "passthrough", bin_cols)

    ])

    return preprocessor


def preparer_donnees(X, y, sauvegarder=False):

    params = load_params()["preprocessing"]

    # Séparation Train/Test

    X_train, X_test, y_train, y_test = (
        diviser_dataset(X, y)
    )

    # Suppression des variables redondantes

    X_train, X_test, variables_retires = (
        supprimer_variables_redondantes(
            X_train,
            X_test
        )
    )

    # Calcul des bornes sur Train uniquement

    bornes = calculer_bornes(X_train)

    # Identification des types de variables

    num_cols, cat_cols, bin_cols = (
        identifier_variables(X_train)
    )

    # Création du preprocessor

    preprocessor = creer_preprocessor(
        num_cols,
        cat_cols,
        bin_cols,
        bornes
    )

    # Apprentissage sur Train uniquement

    X_train_prep = preprocessor.fit_transform(
        X_train
    )

    X_test_prep = preprocessor.transform(
        X_test
    )

    # Récupération des noms des variables

    feature_names = (
        preprocessor.get_feature_names_out()
    )

    # Conversion en DataFrame

    X_train_final = pd.DataFrame(
        X_train_prep,
        columns=feature_names,
        index=X_train.index
    )

    X_test_final = pd.DataFrame(
        X_test_prep,
        columns=feature_names,
        index=X_test.index
    )

    # Vérifications

    assert X_train_final.isna().sum().sum() == 0
    assert X_test_final.isna().sum().sum() == 0

    assert X_train_final.columns.equals(
        X_test_final.columns
    )

    assert X_train_final.index.equals(y_train.index)
    assert X_test_final.index.equals(y_test.index)

    # Métadonnées

    metadata = {
        "utiliser_meteo": params["utiliser_meteo"],
        "colonnes_supprimees": params[
            "colonnes_supprimees"
        ],
        "variables_redondantes": variables_retires,
        "colonnes_entree": X_train.columns.tolist(),
        "colonnes_sortie": feature_names.tolist(),
        "bornes_capping": bornes,
        "variables_numeriques": num_cols,
        "variables_categorielles": cat_cols,
        "variables_binaires": bin_cols
    }

    # Affichage des résultats

    print("Variables numériques :", len(num_cols))
    print("Variables catégorielles :", len(cat_cols))
    print("Variables binaires :", len(bin_cols))

    print("Train préparé :", X_train_final.shape)
    print("Test préparé :", X_test_final.shape)

    print("Colonnes finales :", len(feature_names))

    # Sauvegarde facultative

    if sauvegarder:

        PROCESSED_DIR.mkdir(
            parents=True,
            exist_ok=True
        )

        MODELS_DIR.mkdir(
            parents=True,
            exist_ok=True
        )

        X_train_final.to_csv(
            PROCESSED_DIR / "X_train.csv",
            index=False
        )

        X_test_final.to_csv(
            PROCESSED_DIR / "X_test.csv",
            index=False
        )

        y_train.to_csv(
            PROCESSED_DIR / "y_train.csv",
            index=False
        )

        y_test.to_csv(
            PROCESSED_DIR / "y_test.csv",
            index=False
        )

        X_train.to_csv(
            PROCESSED_DIR / "X_train_raw.csv",
            index=False
        )

        X_test.to_csv(
            PROCESSED_DIR / "X_test_raw.csv",
            index=False
        )

        joblib.dump(
            preprocessor,
            MODELS_DIR / "preprocessor.joblib"
        )

        joblib.dump(
            metadata,
            MODELS_DIR / "preprocessing_metadata.joblib"
        )

        print("Fichiers sauvegardés avec succès.")

    return (
        X_train_final,
        X_test_final,
        y_train,
        y_test,
        preprocessor,
        metadata
    )


def verifier_compatibilite(
    X_train,
    X_test,
    y_train,
    y_test
):

    print("\n--- Vérification de compatibilité ---")

    resultats = {}

    for nom, nouveau in [
        ("X_train", X_train),
        ("X_test", X_test),
        ("y_train", y_train.to_frame()),
        ("y_test", y_test.to_frame())
    ]:

        ancien = pd.read_csv(
            PROCESSED_DIR / f"{nom}.csv"
        )

        nouveau = nouveau.reset_index(drop=True)

        identique = (
            ancien.shape == nouveau.shape
            and ancien.columns.equals(nouveau.columns)
            and np.allclose(
                ancien.to_numpy(),
                nouveau.to_numpy(),
                rtol=1e-7,
                atol=1e-9
            )
        )

        resultats[nom] = identique

        print(f"{nom} compatible : {identique}")

    return all(resultats.values())


def main():

    params = load_params()["data"]

    # Chargement du dataset intégré

    df = pd.read_csv(
        ROOT_DIR / params["integrated"],
        parse_dates=["time"]
    )

    # Nettoyage

    df = nettoyer_donnees(df)

    # Feature Engineering

    df = construire_features(df)

    # Séparation des variables et de la cible

    X, y = separer_cible(df)

    # Prétraitement sans écraser les fichiers

    X_train, X_test, y_train, y_test, _, _ = (
        preparer_donnees(
            X,
            y,
            sauvegarder=False
        )
    )

    # Vérification de compatibilité

    compatible = verifier_compatibilite(
        X_train,
        X_test,
        y_train,
        y_test
    )

    if compatible:

        print("\nPrétraitement réussi.")
        print("Tous les datasets sont compatibles.")

    else:

        print("\nPrétraitement exécuté.")
        print("Des différences ont été détectées.")
        print("Aucun fichier existant n'a été modifié.")


if __name__ == "__main__":
    main()