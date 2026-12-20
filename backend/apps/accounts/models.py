from django.db import models
from django.contrib.auth.models import AbstractUser


class User(AbstractUser):

    ROLE_CHOICES = [
        ("client", "Client"),
        ("manager", "Gestionnaire"),
    ]

    role = models.CharField(
        max_length=20,
        choices=ROLE_CHOICES,
        default="client"
    )

    email = models.EmailField(unique=True)

    phone = models.CharField(
        max_length=20,
        blank=True
    )

    def __str__(self):
        return self.username

    class Meta:
        verbose_name = "Utilisateur"
        verbose_name_plural = "Utilisateurs"