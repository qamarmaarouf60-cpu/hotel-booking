"""
URL configuration for config project.

The `urlpatterns` list routes URLs to views. For more information please see:
    https://docs.djangoproject.com/en/5.2/topics/http/urls/
Examples:
Function views
    1. Add an import:  from my_app import views
    2. Add a URL to urlpatterns:  path('', views.home, name='home')
Class-based views
    1. Add an import:  from other_app.views import Home
    2. Add a URL to urlpatterns:  path('', Home.as_view(), name='home')
Including another URLconf
    1. Import the include() function: from django.urls import include, path
    2. Add a URL to urlpatterns:  path('blog/', include('blog.urls'))
"""
from django.contrib import admin
from django.urls import path, include

from drf_spectacular.views import (
    SpectacularAPIView,
    SpectacularSwaggerView,
)


urlpatterns = [

    # Administration Django

    path(
        "admin/",
        admin.site.urls
    ),

    # Authentification JWT

    path(
        "api/auth/",
        include("apps.accounts.urls")
    ),

    # Hotels, chambres et reservations

    path(
        "api/",
        include("apps.bookings.urls")
    ),

    # Machine Learning

    path(
        "api/predictions/",
        include("apps.predictions.urls")
    ),

    # Documentation Swagger

    path(
        "api/schema/",
        SpectacularAPIView.as_view(),
        name="schema"
    ),

    path(
        "api/docs/",
        SpectacularSwaggerView.as_view(
            url_name="schema"
        ),
        name="swagger-ui"
    ),
]

urlpatterns += [

    path(
        "api/presentation/",
        include("apps.presentation.urls")
    ),

]