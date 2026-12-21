from sklearn.neighbors import KNeighborsClassifier


def creer_modele():

    return KNeighborsClassifier(
        n_neighbors=5,
        weights="uniform",
        metric="minkowski",
        p=2,
        n_jobs=-1
    )