from django.contrib import admin

from .models import Hotel, Room, Reservation


@admin.register(Hotel)
class HotelAdmin(admin.ModelAdmin):

    list_display = (
        "id",
        "name",
        "hotel_type",
        "city",
        "stars",
        "is_active",
    )

    list_filter = (
        "hotel_type",
        "city",
        "stars",
        "is_active",
    )

    search_fields = (
        "name",
        "city",
        "address",
    )

    ordering = ("name",)

    readonly_fields = ("created_at",)


@admin.register(Room)
class RoomAdmin(admin.ModelAdmin):

    list_display = (
        "id",
        "hotel",
        "number",
        "room_type",
        "capacity",
        "price_per_night",
        "is_active",
    )

    list_filter = (
        "hotel",
        "room_type",
        "is_active",
    )

    search_fields = (
        "number",
        "hotel__name",
    )

    ordering = ("hotel", "number")

    readonly_fields = ("created_at",)


@admin.register(Reservation)
class ReservationAdmin(admin.ModelAdmin):

    list_display = (
        "id",
        "user",
        "room",
        "arrival_date",
        "departure_date",
        "number_of_nights",
        "total_price",
        "status",
    )

    list_filter = (
        "status",
        "room__hotel",
        "deposit_type",
        "arrival_date",
    )

    search_fields = (
        "user__username",
        "user__email",
        "room__number",
        "room__hotel__name",
    )

    readonly_fields = (
        "total_price",
        "number_of_nights",
        "created_at",
        "updated_at",
    )

    ordering = ("-created_at",)