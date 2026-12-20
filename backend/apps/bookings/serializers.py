from math import isclose

from django.contrib.auth import get_user_model
from django.core.exceptions import ValidationError
from django.db import transaction
from django.utils import timezone

from rest_framework import serializers

from .models import Hotel, Room, Reservation
from apps.predictions.models import Prediction


User = get_user_model()


class ClientSerializer(serializers.ModelSerializer):

    class Meta:

        model = User

        fields = [
            "id",
            "username",
            "first_name",
            "last_name",
            "email",
        ]


class HotelSerializer(serializers.ModelSerializer):

    class Meta:

        model = Hotel

        fields = [
            "id",
            "name",
            "hotel_type",
            "city",
            "address",
            "description",
            "stars",
            "is_active",
        ]


class RoomSerializer(serializers.ModelSerializer):

    hotel_name = serializers.CharField(
        source="hotel.name",
        read_only=True
    )

    class Meta:

        model = Room

        fields = [
            "id",
            "hotel",
            "hotel_name",
            "number",
            "room_type",
            "capacity",
            "price_per_night",
            "description",
            "is_active",
        ]


class ReservationSerializer(serializers.ModelSerializer):

    user = serializers.PrimaryKeyRelatedField(
        queryset=User.objects.filter(
            role="client",
            is_active=True
        ),
        required=False
    )

    username = serializers.CharField(
        source="user.username",
        read_only=True
    )

    client_phone = serializers.SerializerMethodField()

    hotel_name = serializers.CharField(
        source="room.hotel.name",
        read_only=True
    )

    room_number = serializers.CharField(
        source="room.number",
        read_only=True
    )

    room_type = serializers.CharField(
        source="room.room_type",
        read_only=True
    )

    number_of_nights = serializers.IntegerField(
        read_only=True
    )

    prediction_id = serializers.IntegerField(
        required=False,
        min_value=1,
        write_only=True
    )

    risk_level = serializers.SerializerMethodField()

    probability_percentage = serializers.SerializerMethodField()

    last_prediction_at = serializers.SerializerMethodField()

    prediction_stale = serializers.SerializerMethodField()

    class Meta:

        model = Reservation

        fields = [
            "id",
            "user",
            "username",
            "client_phone",
            "room",
            "hotel_name",
            "room_number",
            "room_type",
            "arrival_date",
            "departure_date",
            "adults",
            "children",
            "babies",
            "deposit_type",
            "parking_required",
            "special_requests",
            "status",
            "number_of_nights",
            "total_price",
            "prediction_id",
            "risk_level",
            "probability_percentage",
            "last_prediction_at",
            "prediction_stale",
            "created_at",
            "updated_at",
        ]

        read_only_fields = [
            "id",
            "status",
            "total_price",
            "created_at",
            "updated_at",
        ]

    def get_fields(self):

        fields = super().get_fields()

        request = self.context.get("request")

        if request and getattr(request.user, "role", None) == "client":

            for name in [
                "risk_level",
                "probability_percentage",
                "last_prediction_at",
                "prediction_stale",
            ]:

                fields.pop(name, None)

        return fields

    def get_client_phone(self, obj):

        return (
            getattr(obj.user, "phone", None)
            or getattr(obj.user, "phone_number", None)
        )

    def get_latest_prediction(self, obj):

        if not hasattr(obj, "_latest_prediction"):

            obj._latest_prediction = (
                obj.predictions.order_by(
                    "-created_at", "-pk"
                ).first()
            )

        return obj._latest_prediction

    def get_risk_level(self, obj):

        prediction = self.get_latest_prediction(obj)

        return prediction.risk_level if prediction else None

    def get_probability_percentage(self, obj):

        prediction = self.get_latest_prediction(obj)

        return (
            prediction.probability_percentage
            if prediction else None
        )

    def get_last_prediction_at(self, obj):

        prediction = self.get_latest_prediction(obj)

        return prediction.created_at if prediction else None

    def get_prediction_stale(self, obj):

        prediction = self.get_latest_prediction(obj)

        return (
            prediction.created_at < obj.updated_at
            if prediction else None
        )

    def validate(self, attrs):

        instance = self.instance

        request = self.context.get("request")

        current_user = getattr(request, "user", None)

        role = getattr(current_user, "role", None)

        # Verification du role client

        if role == "client":

            if instance is not None:

                raise serializers.ValidationError(
                    "Seul un gestionnaire peut modifier une reservation."
                )

            if (
                "user" in attrs
                and attrs["user"].pk != current_user.pk
            ):

                raise serializers.ValidationError({
                    "user":
                        "Vous ne pouvez reserver que pour votre propre compte."
                })

            if "prediction_id" in attrs:

                raise serializers.ValidationError({
                    "prediction_id":
                        "Ce champ est reserve aux gestionnaires."
                })

            attrs["user"] = current_user

        elif instance is None and "user" not in attrs:

            raise serializers.ValidationError({
                "user": "Selectionnez un client."
            })

        # Verification des dates

        arrival_date = attrs.get(
            "arrival_date",
            getattr(instance, "arrival_date", None)
        )

        departure_date = attrs.get(
            "departure_date",
            getattr(instance, "departure_date", None)
        )

        if instance and instance.status in [
            "canceled", "completed"
        ]:

            raise serializers.ValidationError(
                "Cette reservation ne peut plus etre modifiee."
            )

        dates_modifiees = (
            instance is None
            or arrival_date != instance.arrival_date
            or departure_date != instance.departure_date
        )

        if dates_modifiees and arrival_date < timezone.localdate():

            raise serializers.ValidationError({
                "arrival_date":
                    "La date d'arrivee ne peut pas etre passee."
            })

        if departure_date <= arrival_date:

            raise serializers.ValidationError({
                "departure_date":
                    "La date de depart doit etre apres "
                    "la date d'arrivee."
            })

        if instance and "prediction_id" in attrs:

            raise serializers.ValidationError({
                "prediction_id":
                    "Ce champ est reserve a la creation."
            })

        return attrs

    @transaction.atomic
    def create(self, validated_data):

        prediction_id = validated_data.pop(
            "prediction_id", None
        )

        try:

            reservation = Reservation.objects.create(
                **validated_data
            )

            if prediction_id is not None:

                self.associer_prediction(
                    reservation,
                    prediction_id
                )

            return reservation

        except ValidationError as error:

            raise serializers.ValidationError(
                error.message_dict
                if hasattr(error, "message_dict")
                else error.messages
            )

    def associer_prediction(self, reservation, prediction_id):

        from apps.predictions.features import (
            preparer_variables_reservation
        )

        prediction = Prediction.objects.filter(
            pk=prediction_id,
            reservation__isnull=True
        ).first()

        if prediction is None:

            raise serializers.ValidationError({
                "prediction_id":
                    "Prediction inexistante ou deja associee."
            })

        variables = preparer_variables_reservation(
            reservation
        )

        differences = []

        for nom, valeur in variables.items():

            ancienne_valeur = prediction.input_data.get(nom)

            if isinstance(valeur, (int, float)):

                try:

                    identique = isclose(
                        float(ancienne_valeur),
                        float(valeur),
                        abs_tol=0.000001
                    )

                except (TypeError, ValueError):

                    identique = False

            else:

                identique = ancienne_valeur == valeur

            if not identique:

                differences.append(nom)

        if differences:

            raise serializers.ValidationError({
                "prediction_id":
                    "La prediction ne correspond pas "
                    "a la reservation.",
                "variables_differentes": differences
            })

        lignes = Prediction.objects.filter(
            pk=prediction_id,
            reservation__isnull=True
        ).update(reservation=reservation)

        if lignes != 1:

            raise serializers.ValidationError({
                "prediction_id":
                    "Cette prediction est deja utilisee."
            })

    def update(self, instance, validated_data):

        try:

            for nom, valeur in validated_data.items():

                setattr(instance, nom, valeur)

            instance.save()

            return instance

        except ValidationError as error:

            raise serializers.ValidationError(
                error.message_dict
                if hasattr(error, "message_dict")
                else error.messages
            )


class ReservationStatusSerializer(serializers.Serializer):

    status = serializers.ChoiceField(
        choices=Reservation.STATUS_CHOICES
    )


class AvailabilitySerializer(serializers.Serializer):

    arrival_date = serializers.DateField()

    departure_date = serializers.DateField()

    guests = serializers.IntegerField(
        min_value=1,
        default=1
    )

    def validate(self, attrs):

        if attrs["arrival_date"] < timezone.localdate():

            raise serializers.ValidationError({
                "arrival_date":
                    "La date d'arrivee ne peut pas etre passee."
            })

        if attrs["departure_date"] <= attrs["arrival_date"]:

            raise serializers.ValidationError({
                "departure_date":
                    "La date de depart doit etre apres "
                    "la date d'arrivee."
            })

        return attrs