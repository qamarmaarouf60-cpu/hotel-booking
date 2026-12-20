from django.contrib import admin

from .models import Prediction


@admin.register(Prediction)
class PredictionAdmin(admin.ModelAdmin):

    list_display = (
        "id",
        "reservation",
        "model_name",
        "prediction",
        "probability_percentage",
        "risk_level",
        "created_at",
    )

    list_filter = (
        "model_name",
        "prediction",
        "risk_level",
        "created_at",
    )

    search_fields = (
        "reservation__user__username",
        "model_name",
    )

    readonly_fields = (
        "reservation",
        "model_name",
        "prediction",
        "probability",
        "probability_percentage",
        "risk_level",
        "input_data",
        "created_at",
    )

    ordering = ("-created_at",)

    def has_add_permission(self, request):
        return False

    def has_delete_permission(self, request, obj=None):
        return False