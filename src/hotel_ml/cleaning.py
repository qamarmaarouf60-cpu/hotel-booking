import pandas as pd

from .config import ROOT_DIR, load_params


def nettoyer_donnees(df):
    df = df.copy()

    # Renommer la date d'arrivée
    df = df.rename(columns={"time": "arrival_date"})

    df["arrival_date"] = pd.to_datetime(df["arrival_date"])

    n_avant = len(df)

    print("Dimensions initiales :", df.shape)

    # Suppression des doublons
    df = df.drop_duplicates(keep="first").reset_index(drop=True)

    print("Doublons supprimés :", n_avant - len(df))

    # Traitement des valeurs manquantes
    df["children"] = df["children"].fillna(0)
    df["agent"] = df["agent"].fillna(0)
    df["company"] = df["company"].fillna(0)
    df["country"] = df["country"].fillna("Unknown")

    # Correction des types
    df["children"] = df["children"].astype(int)

    for col in ["agent", "company"]:
        df[col] = df[col].astype(int).astype(str)

    # Vérifications
    print("Valeurs manquantes :", df.isnull().sum().sum())
    print("Dimensions finales :", df.shape)

    return df


def main():
    params = load_params()["data"]

    df = pd.read_csv(
        ROOT_DIR / params["integrated"],
        parse_dates=["time"]
    )

    df = nettoyer_donnees(df)

    print("Nettoyage réussi.")


if __name__ == "__main__":
    main()