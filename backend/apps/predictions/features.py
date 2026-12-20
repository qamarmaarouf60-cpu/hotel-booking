from datetime import timedelta

from django.utils import timezone

from apps.bookings.models import Reservation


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

        "arrival_month": arrival_date.month
    }

    return data