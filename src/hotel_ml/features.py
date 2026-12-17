import pandas as pd

from .config import ROOT_DIR, load_params
from .cleaning import nettoyer_donnees


METEO_COLS = [
    "temp_mean",
    "temp_min",
    "temp_max",
    "precip_sum",
    "wind_mean",
    "wind_max",
    "cloud_mean"
]


def construire_features(df):
    df = df.copy()

    params = load_params()["preprocessing"]

    # Suppression des variables inutiles
    cols_a_supprimer = params["colonnes_supprimees"]

    df = df.drop(columns=cols_a_supprimer)

    # Configuration de la météo
    utiliser_meteo = params["utiliser_meteo"]

    if not utiliser_meteo:
        df = df.drop(columns=METEO_COLS)

    # Construction des variables temporelles
    df["arrival_date"] = pd.to_datetime(
        df["arrival_date"]
    )

    df["arrival_dayofweek"] = (
        df["arrival_date"].dt.day_of_week
    )

    df["arrival_month"] = (
        df["arrival_date"].dt.month
    )

    # Suppression de la date originale
    df = df.drop(columns=["arrival_date"])

    print("Météo utilisée :", utiliser_meteo)
    print("Dimensions après Feature Engineering :", df.shape)

    return df


def separer_cible(df):
    cible = load_params()["data"]["target"]

    X = df.drop(columns=[cible])
    y = df[cible]

    print("Dimensions de X :", X.shape)
    print("Dimensions de y :", y.shape)

    return X, y


def main():
    params = load_params()["data"]

    df = pd.read_csv(
        ROOT_DIR / params["integrated"],
        parse_dates=["time"]
    )

    df = nettoyer_donnees(df)

    df = construire_features(df)

    X, y = separer_cible(df)

    print("Feature Engineering réussi.")


if __name__ == "__main__":
    main()