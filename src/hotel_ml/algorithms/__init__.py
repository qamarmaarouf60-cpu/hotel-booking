from .logistic_regression import (
    creer_modele as creer_logistic_regression
)

from .decision_tree import (
    creer_modele as creer_decision_tree
)

from .random_forest import (
    creer_modele as creer_random_forest
)

from .knn import (
    creer_modele as creer_knn
)

from .svm import (
    creer_modele as creer_svm
)

from .gradient_boosting import (
    creer_modele as creer_gradient_boosting
)

from .xgboost_model import (
    creer_modele as creer_xgboost
)


MODELES = {

    "logistic_regression":
        creer_logistic_regression,

    "decision_tree":
        creer_decision_tree,

    "random_forest":
        creer_random_forest,

    "knn":
        creer_knn,

    "svm":
        creer_svm,

    "gradient_boosting":
        creer_gradient_boosting,

    "xgboost":
        creer_xgboost,

}


def obtenir_modeles():

    return list(MODELES.keys())


def creer_modele(nom_modele, **parametres):

    if nom_modele not in MODELES:

        raise ValueError(
            f"Modele inconnu : {nom_modele}. "
            f"Modeles disponibles : {obtenir_modeles()}"
        )

    model = MODELES[nom_modele]()

    if parametres:

        model.set_params(**parametres)

    return model