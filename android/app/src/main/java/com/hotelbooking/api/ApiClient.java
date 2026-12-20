package com.hotelbooking.api;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;

import java.net.HttpURLConnection;
import java.net.URL;
import java.net.SocketTimeoutException;

import java.nio.charset.StandardCharsets;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ApiClient {

    private static final ExecutorService executor =
            Executors.newFixedThreadPool(2);

    private static final Handler handler =
            new Handler(Looper.getMainLooper());

    public interface Callback {

        void onSuccess(String response);

        void onError(int statusCode, String message);
    }

    public static void request(
            String method,
            String endpoint,
            JSONObject data,
            String token,
            Callback callback
    ) {

        executor.execute(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(
                        ApiConfig.BASE_URL + endpoint
                );

                connection =
                        (HttpURLConnection) url.openConnection();

                connection.setRequestMethod(method);
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.setInstanceFollowRedirects(false);

                connection.setRequestProperty(
                        "Accept", "application/json"
                );

                if (token != null && !token.isEmpty()) {

                    connection.setRequestProperty(
                            "Authorization",
                            "Bearer " + token
                    );
                }

                if (data != null) {

                    connection.setDoOutput(true);

                    connection.setRequestProperty(
                            "Content-Type",
                            "application/json; charset=UTF-8"
                    );

                    try (OutputStream output =
                                 connection.getOutputStream()) {

                        output.write(
                                data.toString().getBytes(
                                        StandardCharsets.UTF_8
                                )
                        );
                    }
                }

                int statusCode =
                        connection.getResponseCode();

                boolean success =
                        statusCode >= 200 && statusCode < 300;

                InputStream stream = success
                        ? connection.getInputStream()
                        : connection.getErrorStream();

                String response = readResponse(stream);

                if (success) {

                    handler.post(() ->
                            callback.onSuccess(response)
                    );

                } else {

                    handler.post(() ->
                            callback.onError(statusCode, response)
                    );
                }

            } catch (SocketTimeoutException e) {

                handler.post(() ->
                        callback.onError(
                                0,
                                "Le serveur met trop de temps à répondre."
                        )
                );

            } catch (Exception e) {

                handler.post(() ->
                        callback.onError(
                                0,
                                "Impossible de communiquer avec le serveur."
                        )
                );

            } finally {

                if (connection != null) {
                    connection.disconnect();
                }
            }
        });
    }

    private static String readResponse(InputStream stream)
            throws Exception {

        if (stream == null) {
            return "";
        }

        StringBuilder result = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        stream,
                        StandardCharsets.UTF_8
                )
        )) {

            String line;

            while ((line = reader.readLine()) != null) {
                result.append(line);
            }
        }

        return result.toString();
    }
}