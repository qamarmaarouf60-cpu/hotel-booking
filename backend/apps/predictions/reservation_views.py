import logging

from django.shortcuts import get_object_or_404

from rest_framework.views import APIView
from rest_framework.response import Response
from rest_framework import status

from apps.bookings.models import Reservation
from apps.bookings.permissions import IsManager

from .features import preparer_variables_reservation

from .services import (
    obtenir_variables_attendues,
    executer_prediction,
)

from .serializers import (
    PredictionSerializer,
    PredictionInputSerializer,
)


logger = logging.getLogger(__name__)


# ==========================================
# PREPARATION DES VARIABLES ML
# ==========================================

class ReservationFeaturesView(APIView):

    permission_classes = [IsManager]

    def get(self, request, pk):

        reservation = get_object_or_404(
            Reservation,
            pk=pk
        )

        try:

            variables = obtenir_variables_attendues()

            data = preparer_variables_reservation(
                reservation
            )

        except FileNotFoundError:

            return Response(
                {"detail": "Preprocessor indisponible."},
                status=status.HTTP_503_SERVICE_UNAVAILABLE
            )

        missing_fields = [

            variable

            for variable in variables

            if variable not in data
        ]

        return Response({

            "reservation_id": reservation.id,

            "automatic_features": data,

            "missing_fields": missing_fields,

            "total_features": len(variables),

            "completed_features": len(data),

            "ready": len(missing_fields) == 0
        })


# ==========================================
# PREDICTION D'UNE RESERVATION
# ==========================================

class ReservationPredictView(APIView):

    permission_classes = [IsManager]

    def post(self, request, pk):

        reservation = get_object_or_404(
            Reservation,
            pk=pk
        )

        if reservation.status not in [
            "pending", "confirmed"
        ]:

            return Response(
                {
                    "detail":
                        "Cette reservation n'est plus active."
                },
                status=status.HTTP_400_BAD_REQUEST
            )

        serializer = PredictionInputSerializer(
            data=request.data
        )

        serializer.is_valid(raise_exception=True)

        try:

            automatic_data = (
                preparer_variables_reservation(
                    reservation
                )
            )

            expected_fields = (
                obtenir_variables_attendues()
            )

            manual_data = serializer.validated_data[
                "input_data"
            ]

            # Conserver uniquement les variables attendues

            input_data = {

                key: value

                for key, value in manual_data.items()

                if key in expected_fields
            }

            # Les donnees Django sont prioritaires

            input_data.update(automatic_data)

            missing_fields = [

                field

                for field in expected_fields

                if field not in input_data
            ]

            if missing_fields:

                return Response(
                    {
                        "detail": "Variables manquantes.",
                        "missing_fields": missing_fields
                    },
                    status=status.HTTP_400_BAD_REQUEST
                )

            prediction = executer_prediction(

                input_data=input_data,

                model_name=serializer.validated_data[
                    "model_name"
                ],

                reservation=reservation
            )

        except FileNotFoundError:

            return Response(
                {"detail": "Modele ML indisponible."},
                status=status.HTTP_503_SERVICE_UNAVAILABLE
            )

        except (ValueError, TypeError) as error:

            return Response(
                {"detail": str(error)},
                status=status.HTTP_400_BAD_REQUEST
            )

        except Exception:

            logger.exception(
                "Erreur de prediction de reservation"
            )

            return Response(
                {"detail": "Erreur interne de prediction."},
                status=status.HTTP_500_INTERNAL_SERVER_ERROR
            )

        return Response(

            PredictionSerializer(prediction).data,

            status=status.HTTP_201_CREATED
        )


# ==========================================
# HISTORIQUE ML D'UNE RESERVATION
# ==========================================

class ReservationPredictionsView(APIView):

    permission_classes = [IsManager]

    def get(self, request, pk):

        reservation = get_object_or_404(
            Reservation,
            pk=pk
        )

        predictions = reservation.predictions.order_by(
            "-created_at"
        )

        latest_prediction = predictions.first()

        return Response({

            "reservation_id": reservation.id,

            "has_prediction": latest_prediction is not None,

            "latest_prediction": (

                PredictionSerializer(
                    latest_prediction
                ).data

                if latest_prediction

                else None
            ),

            "history": PredictionSerializer(

                predictions,

                many=True

            ).data
        })