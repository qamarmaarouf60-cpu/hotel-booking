from datetime import timedelta
from decimal import Decimal

from django.contrib.auth import get_user_model
from django.urls import reverse
from django.utils import timezone
from rest_framework.test import APITestCase

from apps.bookings.models import Hotel, Room, Reservation
from apps.predictions.models import Prediction


class BookingRolesTests(APITestCase):

    @classmethod
    def setUpTestData(cls):

        User = get_user_model()

        cls.manager = User.objects.create_user(
            username="test_manager",
            email="manager@example.test",
            password="Test-Only-987!",
            role="manager",
        )

        cls.owner = User.objects.create_user(
            username="test_client",
            email="client@example.test",
            password="Test-Only-987!",
            role="client",
        )

        cls.other = User.objects.create_user(
            username="test_other",
            email="other@example.test",
            password="Test-Only-987!",
            role="client",
        )

        cls.hotel = Hotel.objects.create(
            name="Hotel de test",
            hotel_type="City Hotel",
            city="Lisbon",
            address="Adresse de test",
            is_active=True,
        )

        cls.room = Room.objects.create(
            hotel=cls.hotel,
            number="T01",
            room_type="double",
            capacity=2,
            price_per_night=Decimal("100.00"),
        )

        cls.inactive_hotel = Hotel.objects.create(
            name="Hotel inactif",
            hotel_type="City Hotel",
            city="Lisbon",
            address="Adresse de test",
            is_active=False,
        )

        today = timezone.localdate()

        cls.first = today + timedelta(days=5)
        cls.last = today + timedelta(days=7)

        cls.booking = Reservation.objects.create(
            user=cls.owner,
            room=cls.room,
            arrival_date=cls.first,
            departure_date=cls.last,
            status="pending",
        )

        cls.canceled = Reservation.objects.create(
            user=cls.other,
            room=cls.room,
            arrival_date=cls.first,
            departure_date=cls.last,
            status="canceled",
        )

        cls.predicted = Reservation.objects.create(
            user=cls.owner,
            room=cls.room,
            arrival_date=cls.first,
            departure_date=cls.last,
            status="canceled",
        )

        cls.prediction = Prediction.objects.create(
            reservation=cls.predicted,
            model_name="logistic_regression",
            prediction=1,
            probability=0.8,
            risk_level="high",
            input_data={},
        )

    def authenticate(self, user):

        self.client.force_authenticate(user=user)

    def detail(self, reservation):

        return reverse(
            "reservation-detail",
            args=[reservation.pk]
        )

    def payload(self):

        return {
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
            "deposit_type": "No Deposit",
            "parking_required": False,
            "special_requests": "",
        }

    # ==========================================
    # TESTS CLIENT
    # ==========================================

    def test_client_sees_active_hotels(self):

        self.authenticate(self.owner)

        response = self.client.get(
            reverse("hotel-list")
        )

        self.assertEqual(response.status_code, 200)

        rows = response.data

        if isinstance(rows, dict):
            rows = rows["results"]

        ids = {row["id"] for row in rows}

        self.assertIn(self.hotel.pk, ids)

        self.assertNotIn(
            self.inactive_hotel.pk,
            ids
        )

    def test_client_can_check_room_availability(self):

        self.authenticate(self.owner)

        payload = self.payload()

        response = self.client.get(
            reverse(
                "available-rooms",
                args=[self.hotel.pk]
            ),
            {
                "arrival_date": payload["arrival_date"],
                "departure_date": payload["departure_date"],
                "guests": 1,
            },
        )

        self.assertEqual(response.status_code, 200)

    def test_client_creates_without_user_field(self):

        self.authenticate(self.owner)

        response = self.client.post(
            reverse("reservation-create"),
            self.payload(),
            format="json"
        )

        self.assertEqual(
            response.status_code,
            201,
            response.data
        )

        booking = Reservation.objects.get(
            pk=response.data["id"]
        )

        self.assertEqual(
            booking.user_id,
            self.owner.pk
        )

        self.assertEqual(booking.status, "pending")

    def test_client_cannot_create_for_other_user(self):

        self.authenticate(self.owner)

        response = self.client.post(
            reverse("reservation-create"),
            {
                **self.payload(),
                "user": self.other.pk,
            },
            format="json",
        )

        self.assertEqual(response.status_code, 400)

    def test_client_list_only_own_and_no_ml(self):

        self.authenticate(self.owner)

        response = self.client.get(
            reverse("reservation-list")
        )

        self.assertEqual(response.status_code, 200)

        rows = response.data

        if isinstance(rows, dict):
            rows = rows["results"]

        ids = {row["id"] for row in rows}

        self.assertIn(self.booking.pk, ids)

        self.assertNotIn(self.canceled.pk, ids)

        for row in rows:

            self.assertNotIn("risk_level", row)

            self.assertNotIn(
                "probability_percentage",
                row
            )

    def test_client_cannot_filter_by_ml_risk(self):

        self.authenticate(self.owner)

        response = self.client.get(
            reverse("reservation-list"),
            {"risk_level": "high"}
        )

        self.assertEqual(response.status_code, 400)

    def test_client_detail_own_only(self):

        self.authenticate(self.owner)

        response = self.client.get(
            self.detail(self.predicted)
        )

        self.assertEqual(response.status_code, 200)

        self.assertNotIn(
            "risk_level",
            response.data
        )

        response = self.client.get(
            self.detail(self.canceled)
        )

        self.assertEqual(response.status_code, 404)

    def test_client_cannot_modify_or_delete(self):

        self.authenticate(self.owner)

        response = self.client.patch(
            self.detail(self.booking),
            {"adults": 2},
            format="json"
        )

        self.assertEqual(response.status_code, 403)

        response = self.client.delete(
            self.detail(self.predicted)
        )

        self.assertEqual(response.status_code, 403)

    def test_client_can_cancel_own_booking(self):

        self.authenticate(self.owner)

        url = reverse(
            "reservation-cancel",
            args=[self.booking.pk]
        )

        response = self.client.post(
            url,
            {},
            format="json"
        )

        self.assertEqual(response.status_code, 200)

        self.assertNotIn(
            "risk_level",
            response.data
        )

        self.booking.refresh_from_db()

        self.assertEqual(
            self.booking.status,
            "canceled"
        )

    def test_client_cannot_cancel_other_booking(self):

        self.authenticate(self.owner)

        url = reverse(
            "reservation-cancel",
            args=[self.canceled.pk]
        )

        response = self.client.post(
            url,
            {},
            format="json"
        )

        self.assertEqual(response.status_code, 404)

    # ==========================================
    # TESTS GESTIONNAIRE
    # ==========================================

    def test_manager_can_create_for_client(self):

        self.authenticate(self.manager)

        response = self.client.post(
            reverse("reservation-create"),
            {
                **self.payload(),
                "user": self.other.pk,
            },
            format="json",
        )

        self.assertEqual(
            response.status_code,
            201,
            response.data
        )

        booking = Reservation.objects.get(
            pk=response.data["id"]
        )

        self.assertEqual(
            booking.user_id,
            self.other.pk
        )

    def test_manager_can_update(self):

        self.authenticate(self.manager)

        response = self.client.patch(
            self.detail(self.booking),
            {"adults": 2},
            format="json"
        )

        self.assertEqual(
            response.status_code,
            200,
            response.data
        )

        self.booking.refresh_from_db()

        self.assertEqual(self.booking.adults, 2)

    def test_manager_can_delete_canceled_without_prediction(self):

        self.authenticate(self.manager)

        pk = self.canceled.pk

        response = self.client.delete(
            self.detail(self.canceled)
        )

        self.assertEqual(response.status_code, 204)

        self.assertFalse(
            Reservation.objects.filter(pk=pk).exists()
        )

    def test_manager_cannot_delete_active_or_predicted(self):

        self.authenticate(self.manager)

        response = self.client.delete(
            self.detail(self.booking)
        )

        self.assertEqual(response.status_code, 409)

        response = self.client.delete(
            self.detail(self.predicted)
        )

        self.assertEqual(response.status_code, 409)

        self.assertTrue(
            Prediction.objects.filter(
                pk=self.prediction.pk
            ).exists()
        )