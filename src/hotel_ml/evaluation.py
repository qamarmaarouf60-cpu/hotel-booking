from sklearn.metrics import (
    accuracy_score,
    precision_score,
    recall_score,
    f1_score,
    confusion_matrix,
    classification_report
)


def calculer_metriques(y_true, y_pred):

    metriques = {
        "accuracy": accuracy_score(
            y_true, y_pred
        ),

        "precision": precision_score(
            y_true, y_pred,
            zero_division=0
        ),

        "recall": recall_score(
            y_true, y_pred,
            zero_division=0
        ),

        "f1_score": f1_score(
            y_true, y_pred,
            zero_division=0
        )
    }

    return metriques


def afficher_metriques(metriques, dataset):

    print(f"\n--- Performances {dataset} ---")

    for nom, valeur in metriques.items():

        print(f"{nom} : {valeur * 100:.2f} %")


def evaluer_modele(model, X, y, dataset="Test"):

    # Prédictions

    y_pred = model.predict(X)

    # Calcul des métriques

    metriques = calculer_metriques(
        y, y_pred
    )

    # Affichage des métriques

    afficher_metriques(
        metriques, dataset
    )

    # Matrice de confusion

    print("\nMatrice de confusion :")

    print(
        confusion_matrix(
            y, y_pred,
            labels=[0, 1]
        )
    )

    # Rapport de classification

    print("\nRapport de classification :")

    print(
        classification_report(
            y,
            y_pred,
            labels=[0, 1],
            target_names=[
                "Non annulee",
                "Annulee"
            ],
            zero_division=0
        )
    )

    return metriques