from datetime import timedelta
from decimal import Decimal

from django.contrib.auth import get_user_model
from django.urls import reverse
from django.utils import timezone

from rest_framework.test import APITestCase

from apps.bookings.models import (
    Hotel,
    Room,
    Reservation,
)


class BookingTests(APITestCase):

    @classmethod
    def setUpTestData(cls):

        User = get_user_model()

        cls.manager = User.objects.create_user(
            username="manager_booking",
            email="manager.booking@example.test",
            password="Test-Only-987!",
            role="manager",
        )

        cls.owner = User.objects.create_user(
            username="client_booking",
            email="client.booking@example.test",
            password="Test-Only-987!",
            role="client",
        )

        cls.hotel = Hotel.objects.create(
            name="Hotel de test",
            hotel_type="City Hotel",
            city="Lisbon",
            address="Adresse de test",
        )

        cls.room = Room.objects.create(
            hotel=cls.hotel,
            number="101",
            room_type="double",
            capacity=2,
            price_per_night=Decimal("100.00"),
        )

        cls.other_room = Room.objects.create(
            hotel=cls.hotel,
            number="102",
            room_type="double",
            capacity=2,
            price_per_night=Decimal("150.00"),
        )

        cls.first = (
            timezone.localdate() + timedelta(days=5)
        )

        cls.last = cls.first + timedelta(days=2)

        cls.reservation = Reservation.objects.create(
            user=cls.owner,
            room=cls.room,
            arrival_date=cls.first,
            departure_date=cls.last,
        )

    def setUp(self):

        self.client.force_authenticate(
            user=self.manager
        )

    def payload(self, **overrides):

        data = {
            "user": self.owner.pk,
            "room": self.room.pk,
            "arrival_date": (
                self.last + timedelta(days=1)
            ).isoformat(),
            "departure_date": (
                self.last + timedelta(days=3)
            ).isoformat(),
            "adults": 1,
            "children": 0,
            "babies": 0,
        }

        data.update(overrides)

        return data

    def create_booking(self, **overrides):

        return self.client.post(
            reverse("reservation-create"),
            self.payload(**overrides),
            format="json",
        )

    def test_create_calculates_total_price(self):

        response = self.create_booking()

        self.assertEqual(
            response.status_code,
            201,
            response.data
        )

        booking = Reservation.objects.get(
            pk=response.data["id"]
        )

        self.assertEqual(
            booking.number_of_nights,
            2
        )

        self.assertEqual(
            booking.total_price,
            Decimal("200.00")
        )

        self.assertEqual(
            booking.status,
            "pending"
        )

    def test_departure_must_be_after_arrival(self):

        response = self.create_booking(
            departure_date=(
                self.last + timedelta(days=1)
            ).isoformat()
        )

        self.assertEqual(response.status_code, 400)

    def test_arrival_cannot_be_in_the_past(self):

        response = self.create_booking(
            arrival_date=(
                timezone.localdate() - timedelta(days=2)
            ).isoformat(),
            departure_date=(
                timezone.localdate() - timedelta(days=1)
            ).isoformat(),
        )

        self.assertEqual(response.status_code, 400)

    def test_capacity_includes_children_and_babies(self):

        response = self.create_booking(
            adults=2,
            children=0,
            babies=1
        )

        self.assertEqual(response.status_code, 400)

    def test_overlapping_reservation_rejected(self):

        response = self.create_booking(
            arrival_date=self.first.isoformat(),
            departure_date=self.last.isoformat(),
        )

        self.assertEqual(response.status_code, 400)

    def test_adjacent_dates_allowed(self):

        response = self.create_booking(
            arrival_date=self.last.isoformat(),
            departure_date=(
                self.last + timedelta(days=1)
            ).isoformat(),
        )

        self.assertEqual(
            response.status_code,
            201,
            response.data
        )

    def test_availability_excludes_occupied_room(self):

        response = self.client.get(
            reverse(
                "available-rooms",
                args=[self.hotel.pk]
            ),
            {
                "arrival_date":
                    self.first.isoformat(),
                "departure_date":
                    self.last.isoformat(),
                "guests": 2,
            },
        )

        self.assertEqual(
            response.status_code,
            200,
            response.data
        )

        rows = response.data

        if isinstance(rows, dict):
            rows = rows["results"]

        ids = {
            row["id"] for row in rows
        }

        self.assertNotIn(
            self.room.pk,
            ids
        )

        self.assertIn(
            self.other_room.pk,
            ids
        )

    def test_inactive_room_rejected(self):

        self.other_room.is_active = False

        self.other_room.save(
            update_fields=["is_active"]
        )

        response = self.create_booking(
            room=self.other_room.pk
        )

        self.assertEqual(response.status_code, 400)

    def test_update_dates_recalculates_total_price(self):

        response = self.client.patch(
            reverse(
                "reservation-detail",
                args=[self.reservation.pk]
            ),
            {
                "departure_date": (
                    self.last + timedelta(days=1)
                ).isoformat()
            },
            format="json",
        )

        self.assertEqual(
            response.status_code,
            200,
            response.data
        )

        self.reservation.refresh_from_db()

        self.assertEqual(
            self.reservation.number_of_nights,
            3
        )

        self.assertEqual(
            self.reservation.total_price,
            Decimal("300.00")
        )

    def test_manager_can_confirm_reservation(self):

        response = self.client.patch(
            reverse(
                "reservation-status",
                args=[self.reservation.pk]
            ),
            {"status": "confirmed"},
            format="json",
        )

        self.assertEqual(
            response.status_code,
            200,
            response.data
        )

        self.reservation.refresh_from_db()

        self.assertEqual(
            self.reservation.status,
            "confirmed"
        )

    def test_invalid_status_transition_rejected(self):

        response = self.client.patch(
            reverse(
                "reservation-status",
                args=[self.reservation.pk]
            ),
            {"status": "completed"},
            format="json",
        )

        self.assertEqual(response.status_code, 400)

        self.reservation.refresh_from_db()

        self.assertEqual(
            self.reservation.status,
            "pending"
        )

    def test_manager_must_select_client_when_creating(self):

        data = self.payload()

        data.pop("user")

        response = self.client.post(
            reverse("reservation-create"),
            data,
            format="json"
        )

        self.assertEqual(response.status_code, 400)

        self.assertIn("user", response.data)