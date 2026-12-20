import math

from rest_framework import serializers

from apps.bookings.models import Reservation

from .models import Prediction


class PredictionInputSerializer(serializers.Serializer):

    model_name = serializers.ChoiceField(

        choices=Prediction.MODEL_CHOICES,

        default="logistic_regression"
    )

    reservation = serializers.PrimaryKeyRelatedField(

        queryset=Reservation.objects.all(),

        required=False,

        allow_null=True
    )

    input_data = serializers.DictField(

        allow_empty=False
    )

    def validate_input_data(self, data):

        for key, value in data.items():

            if value is None:

                raise serializers.ValidationError(
                    f"La variable {key} est manquante."
                )

            if not isinstance(
                value, (str, int, float)
            ):

                raise serializers.ValidationError(
                    f"Type invalide pour {key}."
                )

            if isinstance(value, float):

                if not math.isfinite(value):

                    raise serializers.ValidationError(
                        f"Valeur invalide pour {key}."
                    )

        return data


class PredictionSerializer(serializers.ModelSerializer):

    probability_percentage = serializers.FloatField(

        read_only=True
    )

    risk_label = serializers.CharField(

        source="get_risk_level_display",

        read_only=True
    )

    model_label = serializers.CharField(

        source="get_model_name_display",

        read_only=True
    )

    prediction_label = serializers.SerializerMethodField()

    recommendation = serializers.SerializerMethodField()

    class Meta:

        model = Prediction

        fields = [
            "id",
            "reservation",
            "model_name",
            "model_label",
            "prediction",
            "prediction_label",
            "probability",
            "probability_percentage",
            "risk_level",
            "risk_label",
            "recommendation",
            "input_data",
            "created_at",
        ]

        read_only_fields = fields

    def get_prediction_label(self, obj):

        if obj.prediction == 1:

            return "Annulation probable"

        return "Reservation probablement maintenue"

    def get_recommendation(self, obj):

        if obj.risk_level == "high":

            return (
                "Contacter le client pour confirmer "
                "sa reservation."
            )

        if obj.risk_level == "medium":

            return (
                "Surveiller la reservation et envoyer "
                "un rappel au client."
            )

        return "Suivi normal de la reservation."