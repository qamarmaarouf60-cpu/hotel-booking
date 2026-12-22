from django.urls import path
from . import views

urlpatterns = [
    path("report/", views.report),
    path("form/", views.form),
    path("example/", views.example),
    path("figures/<slug:name>/", views.figure),
]
