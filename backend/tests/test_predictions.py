from datetime import timedelta
from decimal import Decimal
from pathlib import Path
from tempfile import TemporaryDirectory
from unittest.mock import patch

from django.contrib.auth import get_user_model
from django.urls import reverse
from django.utils import timezone

from rest_framework.test import APITestCase

from apps.bookings.models import Hotel, Room, Reservation
from apps.predictions.models import Prediction
from apps.predictions.features import calculer_nuitees


ML_RESULT = {
    "modele": "logistic_regression",
    "prediction": 1,
    "probabilite_annulation": 0.82,
    "niveau_risque": "Eleve",
}


class PredictionTests(APITestCase):

    @classmethod
    def setUpTestData(cls):

        User = get_user_model()

        cls.manager = User.objects.create_user(
            username="manager_prediction",
            email="manager.prediction@example.test",
            password="Test-Only-987!",
            role="manager",
        )

        cls.owner = User.objects.create_user(
            username="client_prediction",
            email="client.prediction@example.test",
            password="Test-Only-987!",
            role="client",
        )

        cls.hotel = Hotel.objects.create(
            name="Hotel de test ML",
            hotel_type="City Hotel",
            city="Lisbon",
            address="Adresse de test",
        )

        cls.room = Room.objects.create(
            hotel=cls.hotel,
            number="201",
            room_type="double",
            capacity=2,
            price_per_night=Decimal("100.00"),
        )

        arrival = (
            timezone.localdate() + timedelta(days=5)
        )

        cls.reservation = Reservation.objects.create(
            user=cls.owner,
            room=cls.room,
            arrival_date=arrival,
            departure_date=arrival + timedelta(days=3),
        )

    def setUp(self):

        self.client.force_authenticate(
            user=self.manager
        )

    def payload(self):

        return {
            "model_name": "logistic_regression",
            "input_data": {
                "hotel": "City Hotel",
                "lead_time": 5
            },
        }

    @patch(
        "apps.predictions.views.obtenir_variables_attendues",
        return_value=["hotel", "lead_time"]
    )
    def test_predict_saves_result(self, expected):

        with patch(
            "hotel_ml.predict.predire_reservation",
            return_value=ML_RESULT
        ) as predict:

            response = self.client.post(
                reverse("predict"),
                self.payload(),
                format="json"
            )

        self.assertEqual(
            response.status_code,
            201,
            response.data
        )

        predict.assert_called_once()

        saved = Prediction.objects.get(
            pk=response.data["id"]
        )

        self.assertEqual(
            saved.model_name,
            "logistic_regression"
        )

        self.assertEqual(saved.prediction, 1)

        self.assertAlmostEqual(
            saved.probability,
            0.82
        )

        self.assertEqual(
            saved.risk_level,
            "high"
        )

        self.assertEqual(
            saved.input_data,
            self.payload()["input_data"]
        )

        self.assertAlmostEqual(
            response.data["probability_percentage"],
            82.0
        )

    @patch(
        "apps.predictions.views.obtenir_variables_attendues",
        return_value=["hotel", "lead_time"]
    )
    def test_missing_features_rejected(self, expected):

        data = self.payload()

        data["input_data"].pop("lead_time")

        response = self.client.post(
            reverse("predict"),
            data,
            format="json"
        )

        self.assertEqual(response.status_code, 400)

        self.assertIn(
            "lead_time",
            response.data["missing_fields"]
        )

        self.assertEqual(
            Prediction.objects.count(),
            0
        )

    @patch(
        "apps.predictions.views.obtenir_variables_attendues",
        side_effect=FileNotFoundError("Preprocessor absent")
    )
    def test_missing_artifacts_returns_503(self, expected):

        response = self.client.post(
            reverse("predict"),
            self.payload(),
            format="json"
        )

        self.assertEqual(response.status_code, 503)

    def test_null_input_rejected(self):

        data = self.payload()

        data["input_data"]["lead_time"] = None

        response = self.client.post(
            reverse("predict"),
            data,
            format="json"
        )

        self.assertEqual(response.status_code, 400)

    def test_client_cannot_access_predictions(self):

        self.client.force_authenticate(
            user=self.owner
        )

        response = self.client.get(
            reverse("prediction-list")
        )

        self.assertEqual(response.status_code, 403)

        response = self.client.post(
            reverse("predict"),
            self.payload(),
            format="json"
        )

        self.assertEqual(response.status_code, 403)

    def test_prediction_history_and_detail(self):

        saved = Prediction.objects.create(
            reservation=self.reservation,
            model_name="logistic_regression",
            prediction=1,
            probability=0.82,
            risk_level="high",
            input_data=self.payload()["input_data"],
        )

        response = self.client.get(
            reverse(
                "reservation-predictions",
                args=[self.reservation.pk]
            )
        )

        self.assertEqual(
            response.status_code,
            200,
            response.data
        )

        self.assertTrue(
            response.data["has_prediction"]
        )

        self.assertEqual(
            response.data["latest_prediction"]["id"],
            saved.pk
        )

        response = self.client.get(
            reverse(
                "prediction-detail",
                args=[saved.pk]
            )
        )

        self.assertEqual(
            response.status_code,
            200,
            response.data
        )

        self.assertEqual(
            response.data["id"],
            saved.pk
        )

    def test_available_models_reflect_artifact_files(self):

        with TemporaryDirectory() as directory:

            path = Path(directory)

            (path / "preprocessor.joblib").touch()

            (path / "logistic_regression.joblib").touch()

            with patch(
                "apps.predictions.services.MODELS_DIR",
                path
            ):

                response = self.client.get(
                    reverse("prediction-models")
                )

        self.assertEqual(
            response.status_code,
            200,
            response.data
        )

        by_name = {
            row["name"]: row["available"]
            for row in response.data
        }

        self.assertTrue(
            by_name["logistic_regression"]
        )

        self.assertFalse(
            by_name["decision_tree"]
        )

    @patch(
        "apps.predictions.reservation_views.obtenir_variables_attendues",
        return_value=["hotel", "lead_time", "country"]
    )
    def test_automatic_reservation_features(self, expected):

        response = self.client.get(
            reverse(
                "reservation-features",
                args=[self.reservation.pk]
            )
        )

        self.assertEqual(
            response.status_code,
            200,
            response.data
        )

        data = response.data["automatic_features"]

        self.assertEqual(
            data["hotel"],
            "City Hotel"
        )

        self.assertEqual(data["adr"], 100.0)

        self.assertIn(
            "country",
            response.data["missing_fields"]
        )

        self.assertFalse(
            response.data["ready"]
        )

        weekends, weekdays = calculer_nuitees(
            self.reservation.arrival_date,
            self.reservation.departure_date
        )

        self.assertEqual(
            weekends + weekdays,
            3
        )

    @patch(
        "apps.predictions.reservation_views.obtenir_variables_attendues",
        return_value=["hotel", "lead_time", "country"]
    )
    def test_reservation_prediction_uses_automatic_data(
        self,
        expected
    ):

        data = self.payload()

        data["input_data"] = {
            "hotel": "Resort Hotel",
            "country": "PRT"
        }

        with patch(
            "hotel_ml.predict.predire_reservation",
            return_value=ML_RESULT
        ) as predict:

            response = self.client.post(
                reverse(
                    "reservation-predict",
                    args=[self.reservation.pk]
                ),
                data,
                format="json",
            )

        self.assertEqual(
            response.status_code,
            201,
            response.data
        )

        sent = predict.call_args.kwargs["reservation"]

        self.assertEqual(
            sent["hotel"],
            "City Hotel"
        )

        self.assertEqual(
            sent["country"],
            "PRT"
        )

        saved = Prediction.objects.get(
            pk=response.data["id"]
        )

        self.assertEqual(
            saved.reservation_id,
            self.reservation.pk
        )

    def test_canceled_reservation_cannot_be_predicted(self):

        self.reservation.status = "canceled"

        self.reservation.save()

        response = self.client.post(
            reverse(
                "reservation-predict",
                args=[self.reservation.pk]
            ),
            self.payload(),
            format="json",
        )

        self.assertEqual(response.status_code, 400)

        self.assertEqual(
            Prediction.objects.count(),
            0
        )