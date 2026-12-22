def creer_modele():

    from xgboost import XGBClassifier

    return XGBClassifier(
        objective="binary:logistic",
        n_estimators=400,
        learning_rate=0.05,
        max_depth=8,
        subsample=0.8,
        colsample_bytree=0.8,
        eval_metric="logloss",
        tree_method="hist",
        enable_categorical=True,
        random_state=42,
        n_jobs=-1
    )