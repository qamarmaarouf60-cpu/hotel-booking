from sklearn.ensemble import GradientBoostingClassifier


def creer_modele():

    return GradientBoostingClassifier(
        n_estimators=100,
        learning_rate=0.1,
        max_depth=3,
        random_state=42
    )