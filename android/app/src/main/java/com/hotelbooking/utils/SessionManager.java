package com.hotelbooking.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.hotelbooking.models.User;

public class SessionManager {

    private static final String PREF_NAME =
            "smartbooking_session";

    private static String accessToken;
    private static String refreshToken;
    private static User user;

    public static void saveSession(
            Context context,
            User connectedUser,
            String access,
            String refresh,
            boolean remember
    ) {

        user = connectedUser;
        accessToken = access;
        refreshToken = refresh;

        SharedPreferences preferences =
                context.getSharedPreferences(
                        PREF_NAME,
                        Context.MODE_PRIVATE
                );

        SharedPreferences.Editor editor =
                preferences.edit();

        if (remember) {

            editor.putString(
                    "remembered_username",
                    user.getUsername()
            );

        } else {

            editor.remove("remembered_username");
        }

        editor.apply();
    }

    public static String getAccessToken() {
        return accessToken;
    }

    public static String getRefreshToken() {
        return refreshToken;
    }

    public static void updateAccessToken(String token) {
        accessToken = token;
    }

    public static User getUser() {
        return user;
    }

    public static boolean isLoggedIn() {

        return user != null
                && accessToken != null
                && !accessToken.isEmpty();
    }

    public static String getRememberedUsername(
            Context context
    ) {

        SharedPreferences preferences =
                context.getSharedPreferences(
                        PREF_NAME,
                        Context.MODE_PRIVATE
                );

        return preferences.getString(
                "remembered_username",
                ""
        );
    }

    public static void logout() {

        user = null;
        accessToken = null;
        refreshToken = null;
    }
}