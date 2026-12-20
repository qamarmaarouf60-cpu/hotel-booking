package com.hotelbooking.utils;

import android.app.AlertDialog;
import android.content.Intent;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.hotelbooking.R;
import com.hotelbooking.activities.auth.LoginActivity;
import com.hotelbooking.api.ApiClient;
import com.hotelbooking.api.ApiConfig;
import com.hotelbooking.models.User;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.util.ArrayList;
import java.util.List;

public abstract class ScreenActivity extends AppCompatActivity {

    private ProgressBar progress;

    private int pending = 0;

    protected boolean active;

    // Configuration de l'activite

    protected boolean setup(int layout, String role) {

        WindowCompat.setDecorFitsSystemWindows(
                getWindow(), false
        );

        setContentView(layout);

        View root = findViewById(R.id.screenRoot);

        progress = findViewById(R.id.screenProgress);

        ViewCompat.setOnApplyWindowInsetsListener(
                root,
                (v, insets) -> {

                    Insets p = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.ime()
                    );

                    v.setPadding(
                            p.left,
                            p.top,
                            p.right,
                            p.bottom
                    );

                    return insets;
                }
        );

        boolean auth = role == null;

        WindowCompat.getInsetsController(getWindow(), root)
                .setAppearanceLightStatusBars(!auth);

        WindowCompat.getInsetsController(getWindow(), root)
                .setAppearanceLightNavigationBars(!auth);

        // Verification de la session et du role

        if (!auth) {

            User user = SessionManager.getUser();

            if (!SessionManager.isLoggedIn()
                    || user == null
                    || !role.equals(user.getRole())) {

                logout();

                return false;
            }
        }

        active = true;

        return true;
    }

    // Verification de l'etat de l'activite

    protected boolean alive() {

        return active
                && !isFinishing()
                && !isDestroyed();
    }

    protected boolean busy() {

        return pending > 0;
    }

    // Indicateur de chargement

    protected void loading(boolean start) {

        pending = Math.max(
                0,
                pending + (start ? 1 : -1)
        );

        if (progress != null) {

            progress.setVisibility(
                    busy() ? View.VISIBLE : View.GONE
            );
        }
    }

    // Affichage des messages

    protected void message(String text) {

        if (alive()) {

            Toast.makeText(
                    this,
                    text,
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // Navigation entre les activites

    protected void open(Class<?> screen) {

        startActivity(new Intent(this, screen));
    }

    // Deconnexion

    protected void logout() {

        active = false;

        SessionManager.logout();

        Intent i = new Intent(
                this,
                LoginActivity.class
        );

        i.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(i);

        finish();
    }

    // Boite de dialogue de confirmation

    protected void confirmLogout() {

        new AlertDialog.Builder(this)

                .setMessage("Se déconnecter ?")

                .setNegativeButton("Retour", null)

                .setPositiveButton(
                        "Déconnexion",
                        (d, w) -> logout()
                )

                .show();
    }

    // Gestion des erreurs HTTP

    protected void showError(int status, String message) {

        if (status == 0) {

            message(message);

            return;
        }

        if (status == 401) {

            message("Session expirée. Reconnectez-vous.");

            logout();

            return;
        }

        try {

            JSONObject error = new JSONObject(message);

            String detail = error.optString("detail");

            if (!detail.isEmpty()) {

                message(detail);

            } else {

                message(error.toString());
            }

        } catch (Exception e) {

            message(
                    "Erreur HTTP "
                    + status
                    + ". Réessayez."
            );
        }
    }

    // Interface de reception des reponses JSON

    public interface JsonResult {

        void receive(Object value) throws Exception;
    }

    // Requete HTTP simple

    protected void request(
            String method,
            String path,
            JSONObject body,
            JsonResult result
    ) {

        request(method, path, body, result, null);
    }

    // Requete HTTP avec gestion des echecs

    protected void request(
            String method,
            String path,
            JSONObject body,
            JsonResult result,
            Runnable failure
    ) {

        if (!alive()) {
            return;
        }

        loading(true);

        ApiClient.request(

                method,

                path,

                body,

                SessionManager.getAccessToken(),

                new ApiClient.Callback() {

                    @Override
                    public void onSuccess(String response) {

                        if (!alive()) {
                            return;
                        }

                        loading(false);

                        try {

                            Object value =
                                    response.trim().isEmpty()
                                    ? new JSONObject()
                                    : new JSONTokener(response)
                                            .nextValue();

                            result.receive(value);

                        } catch (Exception e) {

                            message(
                                "Réponse du serveur invalide."
                            );

                            if (failure != null) {
                                failure.run();
                            }
                        }
                    }

                    @Override
                    public void onError(
                            int status,
                            String response
                    ) {

                        if (!alive()) {
                            return;
                        }

                        loading(false);

                        showError(status, response);

                        if (alive() && failure != null) {
                            failure.run();
                        }
                    }
                }
        );
    }

    // Interface de reception des listes

    public interface ListResult {

        void receive(
                List<JSONObject> items
        ) throws Exception;
    }

    // Recuperation d'une liste

    protected void list(
            String path,
            ListResult result
    ) {

        list(path, result, null);
    }

    protected void list(
            String path,
            ListResult result,
            Runnable failure
    ) {

        loadPage(
                path,
                new ArrayList<>(),
                result,
                failure,
                0
        );
    }

    // Gestion de la pagination Django REST Framework

    private void loadPage(
            String path,
            List<JSONObject> output,
            ListResult result,
            Runnable failure,
            int page
    ) {

        request("GET", path, null, response -> {

            JSONArray rows;

            String next = "";

            if (response instanceof JSONArray) {

                rows = (JSONArray) response;

            } else {

                JSONObject json = (JSONObject) response;

                rows = json.optJSONArray("results");

                if (rows == null) {
                    rows = json.optJSONArray("models");
                }

                if (rows == null) {
                    rows = json.optJSONArray("available_models");
                }

                if (rows == null) {
                    throw new IllegalArgumentException();
                }

                if (!json.isNull("next")) {
                    next = json.optString("next");
                }
            }

            for (int i = 0; i < rows.length(); i++) {

                output.add(rows.getJSONObject(i));
            }

            if (next.startsWith(ApiConfig.BASE_URL)
                    && page < 99) {

                loadPage(
                        next.substring(
                                ApiConfig.BASE_URL.length()
                        ),
                        output,
                        result,
                        failure,
                        page + 1
                );

            } else if (next.isEmpty()) {

                result.receive(output);

            } else {

                message(
                    "Pagination inattendue. Vérifiez l'API."
                );

                if (failure != null) {
                    failure.run();
                }
            }

        }, failure);
    }

    // Configuration d'une liste deroulante

    protected void spinner(
            Spinner view,
            List<String> labels
    ) {

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        labels
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        view.setAdapter(adapter);
    }

    // Traduction des statuts des reservations

    protected String status(String value) {

        switch (value) {

            case "pending":
                return "En attente";

            case "confirmed":
                return "Confirmée";

            case "canceled":
                return "Annulée";

            case "completed":
                return "Terminée";

            default:
                return value;
        }
    }

    // Creation d'un objet JSON

    protected static JSONObject object(
            String key,
            Object value
    ) {

        JSONObject data = new JSONObject();

        try {

            data.put(key, value);

        } catch (Exception e) {

            throw new IllegalArgumentException(e);
        }

        return data;
    }
}