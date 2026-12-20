import logging

from rest_framework import generics, status
from rest_framework.views import APIView
from rest_framework.response import Response

from drf_spectacular.utils import extend_schema

from apps.bookings.permissions import IsManager

from .models import Prediction

from .serializers import (
    PredictionInputSerializer,
    PredictionSerializer,
)

from .services import (
    executer_prediction,
    obtenir_modeles_disponibles,
    obtenir_variables_attendues,
)


logger = logging.getLogger(__name__)


# ==========================================
# EXECUTER UNE PREDICTION
# ==========================================

class PredictView(generics.GenericAPIView):

    serializer_class = PredictionInputSerializer

    permission_classes = [IsManager]

    @extend_schema(
        request=PredictionInputSerializer,
        responses={201: PredictionSerializer}
    )
    def post(self, request):

        serializer = self.get_serializer(

            data=request.data
        )

        serializer.is_valid(raise_exception=True)

        data = serializer.validated_data

        input_data = data["input_data"]

        model_name = data["model_name"]

        reservation = data.get("reservation")

        try:

            # Verification des variables ML

            colonnes_attendues = (
                obtenir_variables_attendues()
            )

            colonnes_manquantes = [

                colonne

                for colonne in colonnes_attendues

                if colonne not in input_data
            ]

            if colonnes_manquantes:

                return Response(
                    {
                        "detail": "Variables manquantes.",

                        "missing_fields":
                            colonnes_manquantes
                    },

                    status=status.HTTP_400_BAD_REQUEST
                )

            # Executer la prediction

            prediction = executer_prediction(

                input_data=input_data,

                model_name=model_name,

                reservation=reservation
            )

        except FileNotFoundError:

            return Response(
                {
                    "detail":
                        "Les fichiers Machine Learning "
                        "ne sont pas disponibles."
                },

                status=status.HTTP_503_SERVICE_UNAVAILABLE
            )

        except (ValueError, TypeError) as error:

            return Response(
                {"detail": str(error)},

                status=status.HTTP_400_BAD_REQUEST
            )

        except Exception:

            logger.exception(
                "Erreur pendant la prediction ML"
            )

            return Response(
                {
                    "detail":
                        "Erreur interne pendant la prediction."
                },

                status=status.HTTP_500_INTERNAL_SERVER_ERROR
            )

        resultat = PredictionSerializer(prediction)

        return Response(

            resultat.data,

            status=status.HTTP_201_CREATED
        )


# ==========================================
# HISTORIQUE DES PREDICTIONS
# ==========================================

class PredictionListView(generics.ListAPIView):

    serializer_class = PredictionSerializer

    permission_classes = [IsManager]

    def get_queryset(self):

        predictions = Prediction.objects.select_related(
            "reservation"
        )

        model_name = self.request.query_params.get(
            "model"
        )

        risk_level = self.request.query_params.get(
            "risk"
        )

        reservation_id = self.request.query_params.get(
            "reservation"
        )

        if model_name:

            predictions = predictions.filter(
                model_name=model_name
            )

        if risk_level:

            predictions = predictions.filter(
                risk_level=risk_level
            )

        if reservation_id:

            predictions = predictions.filter(
                reservation_id=reservation_id
            )

        return predictions.order_by("-created_at")


# ==========================================
# DETAIL D'UNE PREDICTION
# ==========================================

class PredictionDetailView(generics.RetrieveAPIView):

    queryset = Prediction.objects.all()

    serializer_class = PredictionSerializer

    permission_classes = [IsManager]


# ==========================================
# MODELES DISPONIBLES
# ==========================================

class AvailableModelsView(APIView):

    permission_classes = [IsManager]

    def get(self, request):

        return Response(
            obtenir_modeles_disponibles()
        )


# ==========================================
# VARIABLES ATTENDUES PAR LE MODELE
# ==========================================

class PredictionFeaturesView(APIView):

    permission_classes = [IsManager]

    def get(self, request):

        try:

            variables = obtenir_variables_attendues()

        except FileNotFoundError:

            return Response(
                {
                    "detail":
                        "Preprocessor indisponible."
                },

                status=status.HTTP_503_SERVICE_UNAVAILABLE
            )

        return Response({
            "total_features": len(variables),

            "features": variables
        })