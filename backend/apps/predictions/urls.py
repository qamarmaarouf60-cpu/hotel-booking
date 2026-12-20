from django.urls import path

from .views import (
    PredictView,
    PredictionListView,
    PredictionDetailView,
    AvailableModelsView,
    PredictionFeaturesView,
)

from .reservation_views import (
    ReservationFeaturesView,
    ReservationPredictView,
    ReservationPredictionsView,
)


urlpatterns = [

    path(
        "",
        PredictionListView.as_view(),
        name="prediction-list"
    ),

    path(
        "predict/",
        PredictView.as_view(),
        name="predict"
    ),

    path(
        "models/",
        AvailableModelsView.as_view(),
        name="prediction-models"
    ),

    path(
        "features/",
        PredictionFeaturesView.as_view(),
        name="prediction-features"
    ),

    path(
        "<int:pk>/",
        PredictionDetailView.as_view(),
        name="prediction-detail"
    ),

    # Variables automatiques d'une reservation

    path(
        "reservations/<int:pk>/features/",
        ReservationFeaturesView.as_view(),
        name="reservation-features"
    ),

    # Prediction associee a une reservation

    path(
        "reservations/<int:pk>/predict/",
        ReservationPredictView.as_view(),
        name="reservation-predict"
    ),

    # Historique ML d'une reservation

    path(
        "reservations/<int:pk>/history/",
        ReservationPredictionsView.as_view(),
        name="reservation-predictions"
    ),
]