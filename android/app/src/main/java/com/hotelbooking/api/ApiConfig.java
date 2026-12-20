package com.hotelbooking.api;

public final class ApiConfig {

    public static final String BASE_URL =
            "http://10.0.2.2:8000/api/";

    public static final String LOGIN = "auth/login/";
    public static final String REGISTER = "auth/register/";
    public static final String REFRESH = "auth/refresh/";
    public static final String PROFILE = "auth/me/";

    private ApiConfig() {
    }
}