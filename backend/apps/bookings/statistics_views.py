from pathlib import Path

import pandas as pd

from django.conf import settings
from django.db.models import Count, Q, Sum
from django.db.models.functions import ExtractMonth
from django.utils import timezone

from rest_framework import serializers, status
from rest_framework.views import APIView
from rest_framework.response import Response

from .models import Hotel, Reservation
from .permissions import IsManager


MOIS = [
    "Janvier",
    "Fevrier",
    "Mars",
    "Avril",
    "Mai",
    "Juin",
    "Juillet",
    "Aout",
    "Septembre",
    "Octobre",
    "Novembre",
    "Decembre",
]


# ==========================================
# PARAMETRES DES STATISTIQUES
# ==========================================

class StatisticsFilterSerializer(serializers.Serializer):

    year = serializers.IntegerField(
        min_value=1900,
        max_value=2100,
        required=False
    )

    hotel = serializers.IntegerField(
        min_value=1,
        required=False
    )


class HistoricalFilterSerializer(serializers.Serializer):

    year = serializers.ChoiceField(
        choices=[2015, 2016, 2017],
        default=2017
    )

    hotel_type = serializers.ChoiceField(
        choices=["City Hotel", "Resort Hotel"],
        required=False
    )


# ==========================================
# STATISTIQUES DE L'APPLICATION
# ==========================================

class MonthlyStatisticsView(APIView):

    permission_classes = [IsManager]

    def get(self, request):

        serializer = StatisticsFilterSerializer(
            data=request.query_params
        )

        serializer.is_valid(raise_exception=True)

        year = serializer.validated_data.get(
            "year",
            timezone.localdate().year
        )

        hotel_id = serializer.validated_data.get("hotel")

        reservations = Reservation.objects.filter(
            arrival_date__year=year
        )

        if hotel_id:

            reservations = reservations.filter(
                room__hotel_id=hotel_id
            )

        statistiques = reservations.annotate(

            month=ExtractMonth("arrival_date")

        ).values("month").annotate(

            total=Count("id"),

            pending=Count(
                "id", filter=Q(status="pending")
            ),

            confirmed=Count(
                "id", filter=Q(status="confirmed")
            ),

            canceled=Count(
                "id", filter=Q(status="canceled")
            ),

            completed=Count(
                "id", filter=Q(status="completed")
            ),

            revenue=Sum(
                "total_price",
                filter=Q(status="completed")
            )

        ).order_by("month")

        statistiques_par_mois = {

            item["month"]: item

            for item in statistiques

        }

        resultat = []

        for numero in range(1, 13):

            data = statistiques_par_mois.get(
                numero, {}
            )

            total = data.get("total", 0)

            canceled = data.get("canceled", 0)

            taux = (
                round(canceled / total * 100, 2)
                if total > 0 else 0
            )

            resultat.append({

                "month": numero,

                "month_name": MOIS[numero - 1],

                "total_reservations": total,

                "pending": data.get("pending", 0),

                "confirmed": data.get("confirmed", 0),

                "canceled": canceled,

                "completed": data.get("completed", 0),

                "cancellation_rate": taux,

                "completed_booking_value": str(
                    data.get("revenue") or 0
                )
            })

        return Response({

            "year": year,

            "hotel": hotel_id,

            "total_reservations": reservations.count(),

            "monthly_statistics": resultat

        })


# ==========================================
# STATISTIQUES HISTORIQUES ET METEO
# ==========================================

class HistoricalStatisticsView(APIView):

    permission_classes = [IsManager]

    def get(self, request):

        serializer = HistoricalFilterSerializer(
            data=request.query_params
        )

        serializer.is_valid(raise_exception=True)

        year = serializer.validated_data["year"]

        hotel_type = serializer.validated_data.get(
            "hotel_type"
        )

        chemin = (
            Path(settings.BASE_DIR).parent
            / "data"
            / "interim"
            / "Dataset_complete.csv"
        )

        if not chemin.exists():

            return Response(
                {
                    "detail":
                        "Dataset historique introuvable."
                },
                status=status.HTTP_503_SERVICE_UNAVAILABLE
            )

        df = pd.read_csv(

            chemin,

            usecols=[
                "time",
                "hotel",
                "city",
                "is_canceled",
                "temp_mean",
                "precip_sum",
            ]
        )

        df["time"] = pd.to_datetime(df["time"])

        df = df[df["time"].dt.year == year]

        if hotel_type:

            df = df[df["hotel"] == hotel_type]

        resultat = []

        for numero in range(1, 13):

            mois = df[df["time"].dt.month == numero]

            total = len(mois)

            canceled = int(
                mois["is_canceled"].sum()
            )

            # Une observation meteo par ville et par jour

            meteo = mois.drop_duplicates(
                subset=["city", "time"]
            )

            temperature = meteo["temp_mean"].mean()

            precipitation = meteo["precip_sum"].mean()

            resultat.append({

                "month": numero,

                "month_name": MOIS[numero - 1],

                "total_reservations": total,

                "canceled": canceled,

                "not_canceled": total - canceled,

                "cancellation_rate": (
                    round(canceled / total * 100, 2)
                    if total > 0 else None
                ),

                "temperature_mean": (
                    round(float(temperature), 2)
                    if pd.notna(temperature) else None
                ),

                "precipitation_mean": (
                    round(float(precipitation), 2)
                    if pd.notna(precipitation) else None
                ),

            })

        return Response({

            "year": year,

            "hotel_type": hotel_type,

            "source": "Dataset_complete.csv",

            "total_reservations": len(df),

            "monthly_statistics": resultat

        })