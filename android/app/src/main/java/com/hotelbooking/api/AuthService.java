package com.hotelbooking.api;

import org.json.JSONException;
import org.json.JSONObject;

public class AuthService {

    public static void login(
            String username,
            String password,
            ApiClient.Callback callback
    ) throws JSONException {

        JSONObject data = new JSONObject();

        data.put("username", username);
        data.put("password", password);

        ApiClient.request(
                "POST",
                ApiConfig.LOGIN,
                data,
                null,
                callback
        );
    }

    public static void register(
            JSONObject data,
            ApiClient.Callback callback
    ) {

        ApiClient.request(
                "POST",
                ApiConfig.REGISTER,
                data,
                null,
                callback
        );
    }

    public static void getProfile(
            String token,
            ApiClient.Callback callback
    ) {

        ApiClient.request(
                "GET",
                ApiConfig.PROFILE,
                null,
                token,
                callback
        );
    }

    public static void refresh(
            String refreshToken,
            ApiClient.Callback callback
    ) throws JSONException {

        JSONObject data = new JSONObject();

        data.put("refresh", refreshToken);

        ApiClient.request(
                "POST",
                ApiConfig.REFRESH,
                data,
                null,
                callback
        );
    }
}