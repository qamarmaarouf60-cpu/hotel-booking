from sklearn.svm import SVC


def creer_modele():

    return SVC(
        kernel="rbf",
        C=1.0,
        gamma="scale",
        probability=True,
        class_weight="balanced",
        cache_size=512,
        random_state=42
    )