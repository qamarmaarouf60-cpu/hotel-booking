from sklearn.neighbors import KNeighborsClassifier
from sklearn.preprocessing import MinMaxScaler
from sklearn.pipeline import Pipeline


def creer_modele():

    return Pipeline([
        (
            "scaler",
            MinMaxScaler()
        ),
        (
            "knn",
            KNeighborsClassifier(
                n_neighbors=5,
                weights="distance",
                metric="minkowski",
                p=1
            )
        )
    ])