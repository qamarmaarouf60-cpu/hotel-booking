from django.db import models
from django.core.validators import MinValueValidator, MaxValueValidator

from apps.bookings.models import Reservation


class Prediction(models.Model):

    MODEL_CHOICES = [
        ("logistic_regression", "Logistic Regression"),
        ("decision_tree", "Decision Tree"),
        ("random_forest", "Random Forest"),
        ("knn", "KNN"),
        ("svm", "SVM"),
        ("gradient_boosting", "Gradient Boosting"),
        ("xgboost", "XGBoost"),
    ]

    PREDICTION_CHOICES = [
        (0, "Non annulee"),
        (1, "Annulee"),
    ]

    RISK_CHOICES = [
        ("low", "Faible"),
        ("medium", "Moyen"),
        ("high", "Eleve"),
    ]

    reservation = models.ForeignKey(
        Reservation,
        on_delete=models.PROTECT,
        related_name="predictions",
        null=True,
        blank=True
    )

    model_name = models.CharField(
        max_length=50,
        choices=MODEL_CHOICES
    )

    prediction = models.PositiveSmallIntegerField(
        choices=PREDICTION_CHOICES
    )

    probability = models.FloatField(
        validators=[
            MinValueValidator(0.0),
            MaxValueValidator(1.0)
        ]
    )

    risk_level = models.CharField(
        max_length=10,
        choices=RISK_CHOICES
    )

    input_data = models.JSONField(default=dict)

    created_at = models.DateTimeField(auto_now_add=True)

    @property
    def probability_percentage(self):
        return round(self.probability * 100, 2)

    def __str__(self):
        return f"{self.model_name} - {self.probability_percentage}%"

    class Meta:
        verbose_name = "Prediction"
        verbose_name_plural = "Predictions"

        ordering = ["-created_at"]

        constraints = [
            models.CheckConstraint(
                condition=models.Q(
                    probability__gte=0,
                    probability__lte=1
                ),
                name="valid_prediction_probability"
            ),
            models.CheckConstraint(
                condition=models.Q(prediction__in=[0, 1]),
                name="valid_prediction_class"
            )
        ]