from django.db import models
from django.conf import settings
from django.core.exceptions import ValidationError
from django.core.validators import MinValueValidator, MaxValueValidator
from decimal import Decimal


class Hotel(models.Model):

    HOTEL_TYPES = [
        ("City Hotel", "City Hotel"),
        ("Resort Hotel", "Resort Hotel"),
    ]

    name = models.CharField(max_length=150)

    hotel_type = models.CharField(
        max_length=20,
        choices=HOTEL_TYPES
    )

    city = models.CharField(max_length=100)

    address = models.CharField(max_length=255)

    description = models.TextField(blank=True)

    stars = models.PositiveSmallIntegerField(
        default=3,
        validators=[
            MinValueValidator(1),
            MaxValueValidator(5)
        ]
    )

    is_active = models.BooleanField(default=True)

    created_at = models.DateTimeField(auto_now_add=True)

    def __str__(self):
        return self.name

    class Meta:
        verbose_name = "Hotel"
        verbose_name_plural = "Hotels"


class Room(models.Model):

    ROOM_TYPES = [
        ("single", "Chambre simple"),
        ("double", "Chambre double"),
        ("family", "Chambre familiale"),
        ("suite", "Suite"),
    ]

    hotel = models.ForeignKey(
        Hotel,
        on_delete=models.PROTECT,
        related_name="rooms"
    )

    number = models.CharField(max_length=10)

    room_type = models.CharField(
        max_length=20,
        choices=ROOM_TYPES
    )

    capacity = models.PositiveSmallIntegerField(
        default=2,
        validators=[MinValueValidator(1)]
    )

    price_per_night = models.DecimalField(
        max_digits=10,
        decimal_places=2,
        validators=[MinValueValidator(Decimal("0.01"))]
    )

    description = models.TextField(blank=True)

    is_active = models.BooleanField(default=True)

    created_at = models.DateTimeField(auto_now_add=True)

    def __str__(self):
        return f"{self.hotel.name} - Chambre {self.number}"

    class Meta:
        verbose_name = "Chambre"
        verbose_name_plural = "Chambres"

        constraints = [
            models.UniqueConstraint(
                fields=["hotel", "number"],
                name="unique_room_number_per_hotel"
            )
        ]


class Reservation(models.Model):

    STATUS_CHOICES = [
        ("pending", "En attente"),
        ("confirmed", "Confirmee"),
        ("canceled", "Annulee"),
        ("completed", "Terminee"),
    ]

    DEPOSIT_TYPES = [
        ("No Deposit", "Sans acompte"),
        ("Non Refund", "Non remboursable"),
        ("Refundable", "Remboursable"),
    ]

    user = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        on_delete=models.PROTECT,
        related_name="reservations"
    )

    room = models.ForeignKey(
        Room,
        on_delete=models.PROTECT,
        related_name="reservations"
    )

    arrival_date = models.DateField()

    departure_date = models.DateField()

    adults = models.PositiveSmallIntegerField(
        default=1,
        validators=[MinValueValidator(1)]
    )

    children = models.PositiveSmallIntegerField(default=0)

    babies = models.PositiveSmallIntegerField(default=0)

    deposit_type = models.CharField(
        max_length=20,
        choices=DEPOSIT_TYPES,
        default="No Deposit"
    )

    parking_required = models.BooleanField(default=False)

    special_requests = models.TextField(blank=True)

    status = models.CharField(
        max_length=20,
        choices=STATUS_CHOICES,
        default="pending"
    )

    total_price = models.DecimalField(
        max_digits=12,
        decimal_places=2,
        default=Decimal("0.00")
    )

    created_at = models.DateTimeField(auto_now_add=True)

    updated_at = models.DateTimeField(auto_now=True)

    @property
    def number_of_nights(self):

        if self.arrival_date and self.departure_date:
            return (self.departure_date - self.arrival_date).days

        return 0

    def clean(self):
        super().clean()

        # 1. Verification des dates
        if self.arrival_date and self.departure_date:

            if self.departure_date <= self.arrival_date:
                raise ValidationError({
                    "departure_date":
                        "La date de depart doit etre apres "
                        "la date d'arrivee."
                })

        # 2. Verification de la chambre
        if not self.room_id:
            return

        room = Room.objects.filter(pk=self.room_id).first()

        if room is None:
            return

        # 3. Verification de la capacite
        if None not in (
            self.adults, self.children, self.babies
        ):
            total_guests = (
                self.adults + self.children + self.babies
            )

            if total_guests > room.capacity:
                raise ValidationError(
                    "Le nombre de personnes depasse "
                    "la capacite de la chambre."
                )

        # 4. Verification des reservations actives
        if self.status in ["pending", "confirmed"]:

            if not room.is_active:
                raise ValidationError({
                    "room": "Cette chambre est inactive."
                })

            if not room.hotel.is_active:
                raise ValidationError({
                    "room": "Cet hotel est inactif."
                })

            # 5. Verification des chevauchements
            if self.arrival_date and self.departure_date:

                reservations = Reservation.objects.filter(
                    room_id=self.room_id,
                    status__in=["pending", "confirmed"],
                    arrival_date__lt=self.departure_date,
                    departure_date__gt=self.arrival_date
                )

                if self.pk:
                    reservations = reservations.exclude(
                        pk=self.pk
                    )

                if reservations.exists():
                    raise ValidationError({
                        "room":
                            "Cette chambre est deja reservee "
                            "pendant cette periode."
                    })

    def save(self, *args, **kwargs):

        # Valider les informations
        self.full_clean()

        recalculer_prix = self._state.adding

        # Comparer avec la reservation existante
        if not self._state.adding:

            ancienne_reservation = Reservation.objects.get(
                pk=self.pk
            )

            if (
                ancienne_reservation.room_id != self.room_id
                or ancienne_reservation.arrival_date != self.arrival_date
                or ancienne_reservation.departure_date != self.departure_date
            ):
                recalculer_prix = True
            else:
                self.total_price = ancienne_reservation.total_price

        # Calculer ou recalculer le prix
        if recalculer_prix:

            self.total_price = (
                self.room.price_per_night
                * self.number_of_nights
            )

        # Inclure le prix dans une sauvegarde partielle
        if kwargs.get("update_fields") is not None:
            kwargs["update_fields"] = (
                set(kwargs["update_fields"]) | {"total_price"}
            )

        # Valider le prix calcule
        self.full_clean()

        super().save(*args, **kwargs)

    def __str__(self):
        return f"Reservation {self.pk} - {self.user.username}"

    class Meta:
        verbose_name = "Reservation"
        verbose_name_plural = "Reservations"

        ordering = ["-created_at"]

        constraints = [
            models.CheckConstraint(
                condition=models.Q(
                    departure_date__gt=models.F("arrival_date")
                ),
                name="valid_reservation_dates"
            )
        ]