def creer_modele():

    from xgboost import XGBClassifier

    return XGBClassifier(
        objective="binary:logistic",
        n_estimators=100,
        learning_rate=0.1,
        max_depth=6,
        eval_metric="logloss",
        tree_method="hist",
        random_state=42,
        n_jobs=-1
    )