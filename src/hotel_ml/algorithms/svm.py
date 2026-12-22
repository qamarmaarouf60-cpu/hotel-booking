from sklearn.svm import SVC


def creer_modele():

    return SVC(
        kernel="rbf",
        C=1,
        gamma="scale",
        probability=True,
        class_weight="balanced",
        cache_size=1000,
        random_state=42
    )