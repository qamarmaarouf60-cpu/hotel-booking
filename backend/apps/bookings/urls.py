from django.urls import path

from .views import (
    ClientListView,
    HotelListView,
    HotelDetailView,
    HotelRoomListView,
    RoomDetailView,
    AvailableRoomListView,
    ReservationListView,
    ReservationCreateView,
    ReservationDetailView,
    ReservationStatusView,
    ReservationCancelView,
    DashboardView,
)

from .statistics_views import (
    MonthlyStatisticsView,
    HistoricalStatisticsView,
)


urlpatterns = [

    path(
        "clients/",
        ClientListView.as_view(),
        name="client-list"
    ),

    path(
        "hotels/",
        HotelListView.as_view(),
        name="hotel-list"
    ),

    path(
        "hotels/<int:pk>/",
        HotelDetailView.as_view(),
        name="hotel-detail"
    ),

    path(
        "hotels/<int:hotel_id>/rooms/",
        HotelRoomListView.as_view(),
        name="hotel-rooms"
    ),

    path(
        "rooms/<int:pk>/",
        RoomDetailView.as_view(),
        name="room-detail"
    ),

    path(
        "hotels/<int:hotel_id>/available-rooms/",
        AvailableRoomListView.as_view(),
        name="available-rooms"
    ),

    path(
        "reservations/",
        ReservationListView.as_view(),
        name="reservation-list"
    ),

    path(
        "reservations/create/",
        ReservationCreateView.as_view(),
        name="reservation-create"
    ),

    path(
        "reservations/<int:pk>/",
        ReservationDetailView.as_view(),
        name="reservation-detail"
    ),

    path(
        "reservations/<int:pk>/status/",
        ReservationStatusView.as_view(),
        name="reservation-status"
    ),

    path(
        "reservations/<int:pk>/cancel/",
        ReservationCancelView.as_view(),
        name="reservation-cancel"
    ),

    path(
        "dashboard/",
        DashboardView.as_view(),
        name="dashboard"
    ),

    path(
        "statistics/monthly/",
        MonthlyStatisticsView.as_view(),
        name="monthly-statistics"
    ),

    path(
        "statistics/historical/",
        HistoricalStatisticsView.as_view(),
        name="historical-statistics"
    ),

]