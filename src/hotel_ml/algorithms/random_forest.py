from sklearn.ensemble import RandomForestClassifier


def creer_modele():

    return RandomForestClassifier(
        n_estimators=100,
        criterion="gini",
        random_state=42,
        class_weight="balanced",
        n_jobs=-1
    )