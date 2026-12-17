import pandas as pd
import numpy as np

from src.hotel_ml.config import ROOT_DIR, load_params
from src.hotel_ml.integration import integrer_datasets


def main():

    params = load_params()["data"]

    # Ancien dataset

    ancien = pd.read_csv(
        ROOT_DIR / params["integrated"],
        parse_dates=["time"]
    )

    # Nouveau dataset

    nouveau = integrer_datasets()

    print("\n=== COMPARAISON DES DATASETS ===")

    print("Ancien dataset :", ancien.shape)
    print("Nouveau dataset :", nouveau.shape)

    print(
        "Ordre des colonnes identique :",
        ancien.columns.equals(nouveau.columns)
    )

    print(
        "Colonnes absentes du nouveau dataset :",
        list(set(ancien.columns) - set(nouveau.columns))
    )

    print(
        "Nouvelles colonnes :",
        list(set(nouveau.columns) - set(ancien.columns))
    )

    if len(ancien) != len(nouveau):

        print("Nombre de lignes different.")
        return

    ancien = ancien.reset_index(drop=True)
    nouveau = nouveau.reset_index(drop=True)

    differences = []

    print("\n=== COMPARAISON DES COLONNES ===")

    for col in ancien.columns:

        if col not in nouveau.columns:
            continue

        a = ancien[col]
        b = nouveau[col]

        if (
            pd.api.types.is_numeric_dtype(a)
            and pd.api.types.is_numeric_dtype(b)
        ):

            identiques = np.isclose(
                a.to_numpy(dtype=float),
                b.to_numpy(dtype=float),
                rtol=1e-7,
                atol=1e-9,
                equal_nan=True
            )

        else:

            identiques = (
                a.astype("string")
                .fillna("<NA>")
                .eq(
                    b.astype("string")
                    .fillna("<NA>")
                )
                .to_numpy()
            )

        nombre = int((~identiques).sum())

        if nombre == 0:

            print(f"{col} : OK")

        else:

            print(
                f"{col} : {nombre} differences"
            )

            differences.append(col)

            indices = np.flatnonzero(
                ~identiques
            )[:5]

            comparaison = pd.DataFrame({
                "ancien": a.iloc[indices].to_numpy(),
                "nouveau": b.iloc[indices].to_numpy()
            })

            print(comparaison.to_string(index=False))

    print("\n=== RESUME ===")

    print(
        "Colonnes avec differences :",
        differences
    )

    print("\n=== DIFFERENCES DE TYPES ===")

    for col in ancien.columns:

        if col not in nouveau.columns:
            continue

        if ancien[col].dtype != nouveau[col].dtype:

            print(
                f"{col} : "
                f"{ancien[col].dtype} -> "
                f"{nouveau[col].dtype}"
            )

    print("\nDiagnostic termine.")
    print("Aucun fichier existant n'a ete modifie.")


if __name__ == "__main__":
    main()