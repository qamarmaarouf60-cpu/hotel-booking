from django.contrib.auth import get_user_model
from django.urls import reverse

from rest_framework.test import APITestCase


class AccountTests(APITestCase):

    @classmethod
    def setUpTestData(cls):

        cls.user = get_user_model().objects.create_user(
            username="client_existant",
            email="client.existant@example.test",
            password="Test-Only-987!",
            role="client",
        )

    def registration_data(self):

        return {
            "username": "nouveau_client",
            "email": "nouveau@example.test",
            "first_name": "Client",
            "last_name": "Test",
            "phone": "0612345678",
            "password": "Secure-Test-987!",
            "password_confirm": "Secure-Test-987!",
        }

    def login(self):

        return self.client.post(
            reverse("login"),
            {
                "username": self.user.username,
                "password": "Test-Only-987!"
            },
            format="json",
        )

    def test_register_client(self):

        data = self.registration_data()

        response = self.client.post(
            reverse("register"),
            data,
            format="json"
        )

        self.assertEqual(
            response.status_code,
            201,
            response.data
        )

        user = get_user_model().objects.get(
            username=data["username"]
        )

        self.assertEqual(user.role, "client")

        self.assertTrue(
            user.check_password(data["password"])
        )

        self.assertNotIn("password", response.data)

        self.assertNotIn(
            "password_confirm",
            response.data
        )

    def test_register_cannot_become_manager(self):

        data = self.registration_data()

        data["role"] = "manager"

        response = self.client.post(
            reverse("register"),
            data,
            format="json"
        )

        self.assertEqual(
            response.status_code,
            201,
            response.data
        )

        user = get_user_model().objects.get(
            username=data["username"]
        )

        self.assertEqual(user.role, "client")

        self.assertFalse(user.is_staff)

    def test_register_duplicate_username(self):

        data = self.registration_data()

        data["username"] = self.user.username

        response = self.client.post(
            reverse("register"),
            data,
            format="json"
        )

        self.assertEqual(response.status_code, 400)

        self.assertIn("username", response.data)

    def test_register_duplicate_email(self):

        data = self.registration_data()

        data["email"] = self.user.email

        response = self.client.post(
            reverse("register"),
            data,
            format="json"
        )

        self.assertEqual(response.status_code, 400)

        self.assertIn("email", response.data)

    def test_register_password_confirmation(self):

        data = self.registration_data()

        data["password_confirm"] = (
            "Autre-Mot-De-Passe-987!"
        )

        response = self.client.post(
            reverse("register"),
            data,
            format="json"
        )

        self.assertEqual(response.status_code, 400)

        self.assertIn(
            "password_confirm",
            response.data
        )

        self.assertFalse(
            get_user_model().objects.filter(
                username=data["username"]
            ).exists()
        )

    def test_login_valid_credentials(self):

        response = self.login()

        self.assertEqual(
            response.status_code,
            200,
            response.data
        )

        self.assertIn("access", response.data)

        self.assertIn("refresh", response.data)

        self.assertEqual(
            response.data["user"]["username"],
            self.user.username
        )

        self.assertEqual(
            response.data["user"]["role"],
            "client"
        )

    def test_login_invalid_password(self):

        response = self.client.post(
            reverse("login"),
            {
                "username": self.user.username,
                "password": "Incorrect-987!"
            },
            format="json",
        )

        self.assertEqual(response.status_code, 401)

    def test_profile_requires_authentication(self):

        response = self.client.get(
            reverse("profile")
        )

        self.assertEqual(response.status_code, 401)

    def test_profile_authenticated_with_jwt(self):

        login_response = self.login()

        self.assertEqual(
            login_response.status_code,
            200
        )

        self.client.credentials(
            HTTP_AUTHORIZATION=(
                "Bearer " + login_response.data["access"]
            )
        )

        response = self.client.get(
            reverse("profile")
        )

        self.assertEqual(
            response.status_code,
            200,
            response.data
        )

        self.assertEqual(
            response.data["id"],
            self.user.pk
        )

        self.assertEqual(
            response.data["email"],
            self.user.email
        )

        self.assertNotIn("password", response.data)

    def test_refresh_token(self):

        login_response = self.login()

        self.assertEqual(
            login_response.status_code,
            200
        )

        response = self.client.post(
            reverse("token_refresh"),
            {
                "refresh":
                    login_response.data["refresh"]
            },
            format="json",
        )

        self.assertEqual(
            response.status_code,
            200,
            response.data
        )

        self.assertIn("access", response.data)