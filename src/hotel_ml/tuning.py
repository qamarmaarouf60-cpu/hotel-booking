import argparse
import time

import pandas as pd

from sklearn.model_selection import (
    GridSearchCV,
    StratifiedKFold,
    train_test_split
)

from sklearn.metrics import (
    f1_score,
    make_scorer
)

from .config import (
    X_TRAIN_PATH,
    Y_TRAIN_PATH
)

from .algorithms import (
    creer_modele,
    obtenir_modeles
)

from .train import preparer_entrainement


RANDOM_STATE = 42


# ==========================================
# GRILLES D'HYPERPARAMETRES
# ==========================================

GRILLES = {

    "logistic_regression": {

        "C": [0.01, 0.1, 1, 10],

        "class_weight": [
            None,
            "balanced"
        ]
    },

    "decision_tree": {

        "criterion": [
            "gini",
            "entropy"
        ],

        "max_depth": [
            6,
            8,
            10,
            15,
            20
        ],

        "min_samples_split": [
            2,
            50
        ],

        "min_samples_leaf": [
            1,
            10,
            25,
            50
        ]
    },

    "random_forest": {

        "n_estimators": [
            100,
            200
        ],

        "max_depth": [
            15,
            25,
            None
        ],

        "min_samples_leaf": [
            1,
            5,
            10
        ],

        "max_features": [
            "sqrt"
        ]
    },

    "knn": {

        "knn__n_neighbors": [
            5,
            11,
            21,
            31
        ],

        "knn__weights": [
            "uniform",
            "distance"
        ],

        "knn__p": [
            1,
            2
        ]
    },

    "svm": {

        "C": [
            0.1,
            1,
            10
        ],

        "gamma": [
            "scale",
            0.01,
            0.1
        ]
    },

    "gradient_boosting": {

        "n_estimators": [
            100,
            200
        ],

        "learning_rate": [
            0.05,
            0.1
        ],

        "max_depth": [
            3,
            5
        ]
    },

    "xgboost": {

        "n_estimators": [
            200,
            400
        ],

        "learning_rate": [
            0.05,
            0.1
        ],

        "max_depth": [
            4,
            6,
            8
        ],

        "subsample": [
            0.8
        ],

        "colsample_bytree": [
            0.8
        ]
    }

}


# ==========================================
# CHARGEMENT DES DONNEES
# ==========================================

def charger_donnees_train():

    X_train = pd.read_csv(
        X_TRAIN_PATH
    )

    y_train = pd.read_csv(
        Y_TRAIN_PATH
    ).squeeze("columns")

    if len(X_train) != len(y_train):

        raise ValueError(
            "Dimensions de X_train et y_train incompatibles."
        )

    if set(y_train.unique()) != {0, 1}:

        raise ValueError(
            "La cible doit contenir les classes 0 et 1."
        )

    print("Donnees d'entrainement chargees.")

    print("X_train :", X_train.shape)

    print("y_train :", y_train.shape)

    return X_train, y_train


# ==========================================
# ECHANTILLON STRATIFIE
# ==========================================

def preparer_echantillon(
    X_train,
    y_train,
    max_samples=15000
):

    if max_samples < 0:

        raise ValueError(
            "max_samples doit etre positif ou nul."
        )

    if (
        max_samples == 0
        or len(X_train) <= max_samples
    ):

        print(
            "Utilisation de toutes les donnees Train."
        )

        return X_train, y_train

    X_tuning, _, y_tuning, _ = train_test_split(

        X_train,

        y_train,

        train_size=max_samples,

        stratify=y_train,

        random_state=RANDOM_STATE
    )

    print(
        "Taille de l'echantillon :",
        len(X_tuning)
    )

    print(
        "\nDistribution de la cible :"
    )

    print(
        y_tuning.value_counts(
            normalize=True
        ).round(4)
    )

    return X_tuning, y_tuning


# ==========================================
# OPTIMISATION D'UN MODELE
# ==========================================

def optimiser_modele(
    nom_modele,
    X_train,
    y_train,
    cv=3,
    max_samples=15000
):

    if nom_modele not in GRILLES:

        raise ValueError(
            f"Modele inconnu : {nom_modele}"
        )

    if cv < 2:

        raise ValueError(
            "cv doit etre superieur ou egal a 2."
        )

    print("\n" + "=" * 60)

    print(
        "OPTIMISATION :",
        nom_modele
    )

    print("=" * 60)

    debut = time.perf_counter()

    # Preparation des donnees

    X_tuning, y_tuning = preparer_echantillon(

        X_train,

        y_train,

        max_samples=max_samples
    )

    # Verification des classes pour la validation croisee

    if (
        y_tuning.nunique() != 2
        or y_tuning.value_counts().min() < cv
    ):

        raise ValueError(
            "Nombre insuffisant d'observations "
            "dans les classes pour la validation croisee."
        )

    # Creation du modele

    model = creer_modele(
        nom_modele
    )

    # Desactivation du calcul des probabilites
    # pendant la recherche des hyperparametres du SVM

    if nom_modele == "svm":

        model.set_params(
            probability=False
        )

    # Equilibrage des classes si necessaire

    parametres_fit = preparer_entrainement(
        model,
        y_tuning
    )

    # Validation croisee stratifiee

    validation = StratifiedKFold(

        n_splits=cv,

        shuffle=True,

        random_state=RANDOM_STATE
    )

    # Metrique d'optimisation

    scorer = make_scorer(

        f1_score,

        zero_division=0
    )

    # Recherche des hyperparametres

    recherche = GridSearchCV(

        estimator=model,

        param_grid=GRILLES[nom_modele],

        scoring=scorer,

        cv=validation,

        n_jobs=1,

        verbose=1,

        refit=False,

        error_score="raise",

        return_train_score=False
    )

    # Execution de la recherche

    recherche.fit(

        X_tuning,

        y_tuning,

        **parametres_fit
    )

    # Meilleurs hyperparametres

    meilleurs_parametres = (
        recherche.best_params_
    )

    meilleur_score = float(
        recherche.best_score_
    )

    # Tableau des performances

    resultats = pd.DataFrame(
        recherche.cv_results_
    )

    resultats = resultats[[

        "params",

        "mean_test_score",

        "std_test_score",

        "rank_test_score",

        "mean_fit_time"

    ]].sort_values(
        "rank_test_score"
    ).reset_index(drop=True)

    # Duree de l'optimisation

    duree = (
        time.perf_counter() - debut
    )

    # Affichage des resultats

    print("\nMeilleurs hyperparametres :")

    for nom, valeur in meilleurs_parametres.items():

        print(
            f"{nom} : {valeur}"
        )

    print(

        "\nMeilleur F1-score CV :",

        round(meilleur_score * 100, 2),

        "%"
    )

    print(

        "Temps d'optimisation :",

        round(duree, 2),

        "secondes"
    )

    return {

        "modele": nom_modele,

        "meilleurs_parametres": meilleurs_parametres,

        "meilleur_f1": meilleur_score,

        "temps_execution": duree,

        "nombre_echantillons": len(X_tuning),

        "nombre_plis": cv,

        "resultats": resultats
    }


# ==========================================
# EXECUTION PRINCIPALE
# ==========================================

def main():

    parser = argparse.ArgumentParser(
        description="Optimisation des hyperparametres"
    )

    parser.add_argument(

        "--modele",

        choices=obtenir_modeles(),

        default="logistic_regression",

        help="Nom du modele a optimiser"
    )

    parser.add_argument(

        "--cv",

        type=int,

        default=3,

        help="Nombre de plis de validation croisee"
    )

    parser.add_argument(

        "--max-samples",

        type=int,

        default=15000,

        help="Nombre de reservations pour le tuning. "
             "0 signifie toutes les donnees."
    )

    args = parser.parse_args()

    X_train, y_train = (
        charger_donnees_train()
    )

    resultat = optimiser_modele(

        nom_modele=args.modele,

        X_train=X_train,

        y_train=y_train,

        cv=args.cv,

        max_samples=args.max_samples
    )

    print("\n=== TABLEAU DES RESULTATS ===")

    print(

        resultat["resultats"].to_string(

            index=False
        )
    )

    print(
        "\nAucun modele existant n'a ete modifie."
    )

    print(
        "Optimisation terminee avec succes."
    )


if __name__ == "__main__":

    main()