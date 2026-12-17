import pandas as pd

from .config import ROOT_DIR, load_params


MOIS = {
    "January": 1,
    "February": 2,
    "March": 3,
    "April": 4,
    "May": 5,
    "June": 6,
    "July": 7,
    "August": 8,
    "September": 9,
    "October": 10,
    "November": 11,
    "December": 12,
}


HOTEL_VERS_VILLE = {
    "City Hotel": "Lisbon",
    "Resort Hotel": "Faro",
}


def preparer_meteo(df):

    df = df.copy()

    df["time"] = pd.to_datetime(df["time"])

    df["time"] = df["time"].dt.normalize()

    return df


def meteo_par_jour(df, ville):

    jour = (
        df.groupby("time")
        .agg(
            temp_mean=("temperature_2m (°C)", "mean"),
            temp_min=("temperature_2m (°C)", "min"),
            temp_max=("temperature_2m (°C)", "max"),
            precip_sum=("precipitation (mm)", "sum"),
            wind_mean=("wind_speed_10m (km/h)", "mean"),
            wind_max=("wind_speed_10m (km/h)", "max"),
            cloud_mean=("cloud_cover (%)", "mean"),
        )
    )

    # Stabilisation des moyennes avant arrondi

    jour["temp_mean"] = jour["temp_mean"].round(10)

    jour["wind_mean"] = jour["wind_mean"].round(10)

    # Arrondi final

    jour = jour.round(2).reset_index()

    jour["city"] = ville

    return jour


def integrer_datasets():

    params = load_params()["data"]

    # Chargement du dataset principal

    df = pd.read_csv(
        ROOT_DIR / params["hotel"]
    )

    # Chargement des datasets météo

    df_faro = pd.read_csv(
        ROOT_DIR / params["weather_faro"],
        skiprows=3
    )

    df_lisbon = pd.read_csv(
        ROOT_DIR / params["weather_lisbon"],
        skiprows=3
    )

    # Préparation des données météo

    df_faro = preparer_meteo(df_faro)

    df_lisbon = preparer_meteo(df_lisbon)

    # Agrégation journalière

    jour_faro = meteo_par_jour(
        df_faro,
        "Faro"
    )

    jour_lisbon = meteo_par_jour(
        df_lisbon,
        "Lisbon"
    )

    meteo = pd.concat(
        [jour_lisbon, jour_faro],
        ignore_index=True
    )

    # Reconstruction de la date d'arrivée

    df["time"] = pd.to_datetime(dict(
        year=df["arrival_date_year"],
        month=df["arrival_date_month"].map(MOIS),
        day=df["arrival_date_day_of_month"],
    ))

    df = df.drop(columns=[
        "arrival_date_year",
        "arrival_date_month",
        "arrival_date_day_of_month"
    ])

    # Association hôtel-ville

    df["city"] = df["hotel"].map(
        HOTEL_VERS_VILLE
    )

    nb_lignes_depart = len(df)

    # Jointure des datasets

    df = df.merge(
        meteo,
        on=["city", "time"],
        how="left",
        validate="many_to_one"
    )

    # Identification des colonnes météo

    colonnes_meteo = [
        c for c in meteo.columns
        if c not in ("city", "time")
    ]

    # Vérification du nombre de lignes

    assert len(df) == nb_lignes_depart, (
        "Des lignes ont été perdues ou dupliquées."
    )

    # Vérification des valeurs manquantes

    valeurs_manquantes = int(
        df[colonnes_meteo].isna().sum().sum()
    )

    assert valeurs_manquantes == 0, (
        "Des valeurs météo sont manquantes."
    )

    # Affichage des résultats

    print("Lignes au départ :", nb_lignes_depart)

    print("Lignes à l'arrivée :", len(df))

    print("Météo manquante :", valeurs_manquantes)

    print("Dimensions finales :", df.shape)

    return df


def main():

    df = integrer_datasets()

    print("Intégration réussie.")


if __name__ == "__main__":
    main()