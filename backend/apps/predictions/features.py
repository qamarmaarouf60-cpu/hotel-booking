from datetime import timedelta

from django.utils import timezone

from apps.bookings.models import Reservation



# Meteo moyenne du mois d'arrivee (donnees 2015-2017)
# City Hotel : Lisbonne, Resort Hotel : Faro
# (temp_max, precip_sum, wind_mean, cloud_mean)

METEO_MOYENNE = {

    "City Hotel": {
        1: (14.5, 3.1, 14.4, 54.1),
        2: (15.0, 2.6, 18.8, 57.0),
        3: (16.0, 1.6, 16.1, 52.5),
        4: (19.6, 1.1, 15.5, 48.9),
        5: (21.4, 3.5, 15.7, 47.0),
        6: (26.0, 0.1, 16.5, 30.9),
        7: (27.5, 0.1, 17.4, 17.1),
        8: (28.0, 0.0, 17.0, 20.3),
        9: (25.2, 0.4, 17.0, 30.2),
        10: (21.5, 2.4, 14.2, 60.9),
        11: (17.3, 2.5, 15.5, 48.1),
        12: (15.6, 1.6, 14.7, 49.4),
    },

    "Resort Hotel": {
        1: (15.8, 1.7, 15.1, 45.2),
        2: (16.1, 2.3, 19.2, 54.7),
        3: (17.3, 1.1, 17.1, 34.0),
        4: (19.5, 1.0, 16.7, 47.0),
        5: (21.5, 2.4, 17.1, 40.4),
        6: (27.0, 0.0, 16.4, 19.4),
        7: (28.7, 0.0, 16.4, 8.5),
        8: (28.3, 0.0, 15.3, 17.0),
        9: (24.8, 0.1, 16.8, 22.5),
        10: (21.5, 3.6, 17.3, 53.5),
        11: (18.7, 1.8, 18.6, 36.1),
        12: (16.8, 2.1, 19.7, 46.8),
    },
}


def calculer_nuitees(arrival_date, departure_date):

    weekend_nights = 0
    week_nights = 0

    date_actuelle = arrival_date

    while date_actuelle < departure_date:

        if date_actuelle.weekday() in [5, 6]:

            weekend_nights += 1

        else:

            week_nights += 1

        date_actuelle += timedelta(days=1)

    return weekend_nights, week_nights


def preparer_variables_reservation(reservation):

    arrival_date = reservation.arrival_date

    departure_date = reservation.departure_date

    booking_date = timezone.localtime(
        reservation.created_at
    ).date()

    weekend_nights, week_nights = calculer_nuitees(
        arrival_date,
        departure_date
    )

    # Historique connu avant la reservation

    historique = Reservation.objects.filter(

        user=reservation.user,

        updated_at__lt=reservation.created_at

    ).exclude(pk=reservation.pk)

    previous_cancellations = historique.filter(
        status="canceled"
    ).count()

    previous_bookings_not_canceled = historique.filter(
        status="completed"
    ).count()

    # Tarif moyen par nuit

    adr = float(
        reservation.total_price
        / reservation.number_of_nights
    )

    # Variables recuperables automatiquement

    data = {

        "hotel": reservation.room.hotel.hotel_type,

        "lead_time": (
            arrival_date - booking_date
        ).days,

        "arrival_date_week_number":
            arrival_date.isocalendar().week,

        "stays_in_weekend_nights": weekend_nights,

        "stays_in_week_nights": week_nights,

        "adults": reservation.adults,

        "children": reservation.children,

        "babies": reservation.babies,

        "is_repeated_guest": int(
            previous_bookings_not_canceled > 0
        ),

        "previous_cancellations":
            previous_cancellations,

        "previous_bookings_not_canceled":
            previous_bookings_not_canceled,

        "deposit_type": reservation.deposit_type,

        "adr": adr,

        "required_car_parking_spaces": int(
            reservation.parking_required
        ),

        "arrival_dayofweek": arrival_date.weekday(),
        "arrival_month": arrival_date.month,

        # Aucune entreprise (cas de 94 % des reservations)

        "company": 0
    }

    # Meteo : moyenne du mois d'arrivee dans la ville de l'hotel

    meteo = METEO_MOYENNE.get(
        reservation.room.hotel.hotel_type
    )

    if meteo:

        temp_max, precip_sum, wind_mean, cloud_mean = (
            meteo[arrival_date.month]
        )

        data.update({
            "temp_max": temp_max,
            "precip_sum": precip_sum,
            "wind_mean": wind_mean,
            "cloud_mean": cloud_mean
        })

    return data