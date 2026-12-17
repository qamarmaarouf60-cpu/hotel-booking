from sklearn.linear_model import LogisticRegression


def creer_modele():

    return LogisticRegression(
        random_state=42,
        max_iter=1000,
        solver="lbfgs",
        class_weight="balanced"
    )