from sklearn.tree import DecisionTreeClassifier


def creer_modele():

    return DecisionTreeClassifier(
        criterion="gini",
        random_state=42,
        class_weight="balanced"
    )