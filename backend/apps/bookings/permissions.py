from rest_framework.permissions import BasePermission


class IsManager(BasePermission):

    message = "Cette action est reservee aux gestionnaires."

    def has_permission(self, request, view):

        return (
            request.user.is_authenticated
            and request.user.role == "manager"
        )


class IsClient(BasePermission):

    message = "Cette action est reservee aux clients."

    def has_permission(self, request, view):

        return (
            request.user.is_authenticated
            and request.user.role == "client"
        )


class IsOwnerOrManager(BasePermission):

    message = "Vous ne pouvez pas acceder a cette reservation."

    def has_permission(self, request, view):

        return (
            request.user.is_authenticated
            and request.user.role in ["manager", "client"]
        )

    def has_object_permission(self, request, view, obj):

        if request.user.role == "manager":
            return True

        return (
            request.user.role == "client"
            and obj.user_id == request.user.id
        )