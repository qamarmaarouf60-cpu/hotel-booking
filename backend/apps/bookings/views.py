from django.contrib.auth import get_user_model
from django.core.exceptions import ValidationError
from django.db import transaction, OperationalError
from django.db.models.deletion import ProtectedError
from django.db.models import Sum, OuterRef, Subquery

from rest_framework import generics, status, serializers
from rest_framework.views import APIView
from rest_framework.response import Response

from apps.predictions.models import Prediction

from .models import Hotel, Room, Reservation

from .serializers import (
    ClientSerializer,
    HotelSerializer,
    RoomSerializer,
    ReservationSerializer,
    ReservationStatusSerializer,
    AvailabilitySerializer,
)

from .permissions import (
    IsManager,
    IsClient,
    IsOwnerOrManager,
)


User = get_user_model()


# ==========================================
# FONCTIONS COMMUNES
# ==========================================

def reservations_avec_risque():

    prediction = Prediction.objects.filter(
        reservation_id=OuterRef("pk")
    ).order_by("-created_at", "-pk")

    return Reservation.objects.select_related(
        "user",
        "room",
        "room__hotel"
    ).annotate(
        dernier_risque=Subquery(
            prediction.values("risk_level")[:1]
        )
    )


class HotelFilterSerializer(serializers.Serializer):

    hotel = serializers.IntegerField(
        min_value=1,
        required=False
    )


class ReservationFilterSerializer(HotelFilterSerializer):

    status = serializers.ChoiceField(
        choices=Reservation.STATUS_CHOICES,
        required=False
    )

    risk_level = serializers.ChoiceField(
        choices=[
            "low",
            "medium",
            "high",
            "unknown",
        ],
        required=False
    )


class DatabaseErrorMixin:

    def handle_exception(self, exc):

        if isinstance(exc, ValidationError):

            return Response(
                {"detail": exc.messages},
                status=status.HTTP_400_BAD_REQUEST
            )

        if isinstance(exc, OperationalError):

            if "locked" in str(exc).lower():

                return Response(
                    {
                        "detail":
                            "Base occupee. Veuillez reessayer."
                    },
                    status=status.HTTP_503_SERVICE_UNAVAILABLE
                )

        return super().handle_exception(exc)


# ==========================================
# CLIENTS
# ==========================================

class ClientListView(generics.ListAPIView):

    serializer_class = ClientSerializer

    permission_classes = [IsManager]

    queryset = User.objects.filter(
        role="client",
        is_active=True
    ).order_by("username")


# ==========================================
# HOTELS
# ==========================================

class HotelListView(generics.ListAPIView):

    serializer_class = HotelSerializer

    permission_classes = [IsManager | IsClient]

    def get_queryset(self):

        queryset = Hotel.objects.all().order_by("name")

        if getattr(self.request.user, "role", None) == "client":

            queryset = queryset.filter(is_active=True)

        return queryset


class HotelDetailView(generics.RetrieveAPIView):

    serializer_class = HotelSerializer

    permission_classes = [IsManager | IsClient]

    def get_queryset(self):

        queryset = Hotel.objects.all()

        if getattr(self.request.user, "role", None) == "client":

            queryset = queryset.filter(is_active=True)

        return queryset


# ==========================================
# CHAMBRES
# ==========================================

class HotelRoomListView(generics.ListAPIView):

    serializer_class = RoomSerializer

    permission_classes = [IsManager | IsClient]

    def get_queryset(self):

        queryset = Room.objects.filter(
            hotel_id=self.kwargs["hotel_id"]
        ).select_related("hotel").order_by("number")

        if getattr(self.request.user, "role", None) == "client":

            queryset = queryset.filter(
                is_active=True,
                hotel__is_active=True
            )

        return queryset


class RoomDetailView(generics.RetrieveAPIView):

    serializer_class = RoomSerializer

    permission_classes = [IsManager | IsClient]

    def get_queryset(self):

        queryset = Room.objects.select_related("hotel")

        if getattr(self.request.user, "role", None) == "client":

            queryset = queryset.filter(
                is_active=True,
                hotel__is_active=True
            )

        return queryset


# ==========================================
# DISPONIBILITE DES CHAMBRES
# ==========================================

class AvailableRoomListView(generics.ListAPIView):

    serializer_class = RoomSerializer

    permission_classes = [IsManager | IsClient]

    def get_queryset(self):

        serializer = AvailabilitySerializer(
            data=self.request.query_params
        )

        serializer.is_valid(raise_exception=True)

        arrival_date = serializer.validated_data[
            "arrival_date"
        ]

        departure_date = serializer.validated_data[
            "departure_date"
        ]

        guests = serializer.validated_data["guests"]

        occupied_rooms = Reservation.objects.filter(
            status__in=["pending", "confirmed"],
            arrival_date__lt=departure_date,
            departure_date__gt=arrival_date
        ).values_list("room_id", flat=True)

        return Room.objects.filter(
            hotel_id=self.kwargs["hotel_id"],
            is_active=True,
            hotel__is_active=True,
            capacity__gte=guests
        ).exclude(
            id__in=occupied_rooms
        ).select_related(
            "hotel"
        ).order_by("price_per_night")


# ==========================================
# LISTE ET FILTRAGE DES RESERVATIONS
# ==========================================

class ReservationListView(generics.ListAPIView):

    serializer_class = ReservationSerializer

    permission_classes = [IsManager | IsClient]

    def get_queryset(self):

        filtre = ReservationFilterSerializer(
            data=self.request.query_params
        )

        filtre.is_valid(raise_exception=True)

        params = filtre.validated_data

        reservations = reservations_avec_risque()

        if getattr(self.request.user, "role", None) == "client":

            reservations = reservations.filter(
                user=self.request.user
            )

            if "risk_level" in params:

                raise serializers.ValidationError({
                    "risk_level":
                        "Ce filtre est reserve aux gestionnaires."
                })

        if "status" in params:

            reservations = reservations.filter(
                status=params["status"]
            )

        if "hotel" in params:

            reservations = reservations.filter(
                room__hotel_id=params["hotel"]
            )

        if params.get("risk_level") == "unknown":

            reservations = reservations.filter(
                dernier_risque__isnull=True
            )

        elif "risk_level" in params:

            reservations = reservations.filter(
                dernier_risque=params["risk_level"]
            )

        return reservations.order_by("-created_at")


# ==========================================
# CREATION D'UNE RESERVATION
# ==========================================

class ReservationCreateView(
    DatabaseErrorMixin,
    generics.CreateAPIView
):

    serializer_class = ReservationSerializer

    permission_classes = [IsManager | IsClient]

    @transaction.atomic
    def create(self, request, *args, **kwargs):

        return super().create(
            request, *args, **kwargs
        )

    def perform_create(self, serializer):

        if self.request.user.role == "client":

            serializer.save(
                user=self.request.user,
                status="pending"
            )

        else:

            serializer.save(status="pending")


# ==========================================
# DETAIL, MODIFICATION ET SUPPRESSION
# ==========================================

class ReservationDetailView(
    DatabaseErrorMixin,
    generics.RetrieveUpdateDestroyAPIView
):

    serializer_class = ReservationSerializer

    permission_classes = [IsManager]

    http_method_names = [
        "get",
        "patch",
        "delete",
        "head",
        "options",
    ]

    def get_permissions(self):

        if self.request.method in [
            "GET", "HEAD", "OPTIONS"
        ]:

            return [IsOwnerOrManager()]

        return [IsManager()]

    def get_queryset(self):

        reservations = reservations_avec_risque()

        if getattr(self.request.user, "role", None) == "client":

            reservations = reservations.filter(
                user=self.request.user
            )

        return reservations

    @transaction.atomic
    def update(self, request, *args, **kwargs):

        return super().update(
            request, *args, **kwargs
        )

    @transaction.atomic
    def destroy(self, request, *args, **kwargs):

        reservation = self.get_object()

        if reservation.status != "canceled":

            return Response(
                {
                    "detail":
                        "Seule une reservation annulee peut etre supprimee."
                },
                status=status.HTTP_409_CONFLICT
            )

        if reservation.predictions.exists():

            return Response(
                {
                    "detail":
                        "Suppression impossible : historique ML a conserver."
                },
                status=status.HTTP_409_CONFLICT
            )

        try:

            reservation.delete()

        except ProtectedError:

            return Response(
                {
                    "detail":
                        "Suppression impossible : donnees liees a conserver."
                },
                status=status.HTTP_409_CONFLICT
            )

        return Response(
            status=status.HTTP_204_NO_CONTENT
        )


# ==========================================
# MODIFICATION DU STATUT
# ==========================================

class ReservationStatusView(
    DatabaseErrorMixin,
    generics.GenericAPIView
):

    queryset = Reservation.objects.all()

    serializer_class = ReservationStatusSerializer

    permission_classes = [IsManager]

    @transaction.atomic
    def patch(self, request, pk):

        serializer = self.get_serializer(
            data=request.data
        )

        serializer.is_valid(raise_exception=True)

        new_status = serializer.validated_data["status"]

        reservation = self.get_object()

        transitions = {
            "pending": ["confirmed", "canceled"],
            "confirmed": ["completed", "canceled"],
            "canceled": [],
            "completed": [],
        }

        if new_status not in transitions[reservation.status]:

            return Response(
                {
                    "detail":
                        "Changement de statut impossible."
                },
                status=status.HTTP_400_BAD_REQUEST
            )

        reservation.status = new_status

        reservation.save()

        return Response(
            ReservationSerializer(reservation).data
        )


# ==========================================
# ANNULATION
# ==========================================

class ReservationCancelView(
    DatabaseErrorMixin,
    generics.GenericAPIView
):

    serializer_class = ReservationSerializer

    permission_classes = [IsOwnerOrManager]

    def get_queryset(self):

        reservations = Reservation.objects.all()

        if getattr(self.request.user, "role", None) == "client":

            reservations = reservations.filter(
                user=self.request.user
            )

        return reservations

    @transaction.atomic
    def post(self, request, pk):

        reservation = self.get_object()

        if reservation.status not in [
            "pending",
            "confirmed"
        ]:

            return Response(
                {
                    "detail":
                        "Cette reservation ne peut pas etre annulee."
                },
                status=status.HTTP_400_BAD_REQUEST
            )

        reservation.status = "canceled"

        reservation.save()

        return Response(
            self.get_serializer(reservation).data
        )


# ==========================================
# DASHBOARD
# ==========================================

class DashboardView(APIView):

    permission_classes = [IsManager]

    def get(self, request):

        filtre = HotelFilterSerializer(
            data=request.query_params
        )

        filtre.is_valid(raise_exception=True)

        hotel_id = filtre.validated_data.get("hotel")

        reservations = reservations_avec_risque()

        hotels = Hotel.objects.all()

        rooms = Room.objects.all()

        if hotel_id:

            reservations = reservations.filter(
                room__hotel_id=hotel_id
            )

            hotels = hotels.filter(id=hotel_id)

            rooms = rooms.filter(hotel_id=hotel_id)

        total = reservations.count()

        pending = reservations.filter(
            status="pending"
        ).count()

        confirmed = reservations.filter(
            status="confirmed"
        ).count()

        canceled = reservations.filter(
            status="canceled"
        ).count()

        completed = reservations.filter(
            status="completed"
        ).count()

        high_risk = reservations.filter(
            status__in=["pending", "confirmed"],
            dernier_risque="high"
        ).count()

        cancellation_rate = (
            round(canceled / total * 100, 2)
            if total > 0 else 0
        )

        revenue = reservations.filter(
            status="completed"
        ).aggregate(
            total=Sum("total_price")
        )["total"] or 0

        return Response({

            "total_hotels": hotels.count(),

            "total_rooms": rooms.count(),

            "total_reservations": total,

            "pending_reservations": pending,

            "confirmed_reservations": confirmed,

            "canceled_reservations": canceled,

            "completed_reservations": completed,

            "high_risk_reservations": high_risk,

            "cancellation_rate": cancellation_rate,

            "completed_booking_value": str(revenue),

        })