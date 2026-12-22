from sklearn.tree import DecisionTreeClassifier


def creer_modele():

    return DecisionTreeClassifier(
        criterion="gini",
        max_depth=20,
        min_samples_split=2,
        min_samples_leaf=50,
        class_weight="balanced",
        random_state=42
    )