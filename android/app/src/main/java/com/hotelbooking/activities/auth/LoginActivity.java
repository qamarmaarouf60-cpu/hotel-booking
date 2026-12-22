package com.hotelbooking.activities.auth;

// Responsable : MOUNTASSIR Ikram

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;

import com.hotelbooking.R;
import com.hotelbooking.activities.admin.DashboardActivity;
import com.hotelbooking.activities.client.ClientHomeActivity;
import com.hotelbooking.api.ApiClient;
import com.hotelbooking.api.AuthService;
import com.hotelbooking.models.User;
import com.hotelbooking.utils.ScreenActivity;
import com.hotelbooking.utils.SessionManager;

import org.json.JSONObject;

public class LoginActivity extends ScreenActivity {

    private EditText username, password;
    private CheckBox remember;
    private Button connect, register;

    private static final int REQUEST_LOCAL_NETWORK = 100;

    private static final String LOCAL_NETWORK_PERMISSION =
            "android.permission.ACCESS_LOCAL_NETWORK";

    private boolean openRegisterAfterPermission = false;

    @Override
    protected void onCreate(Bundle state) {

        super.onCreate(state);

        setup(R.layout.activity_login, null);

        username = findViewById(R.id.etUsername);
        password = findViewById(R.id.etPassword);
        remember = findViewById(R.id.cbRemember);
        connect = findViewById(R.id.btnLogin);
        register = findViewById(R.id.btnRegister);

        String saved =
                SessionManager.getRememberedUsername(this);

        username.setText(saved);

        remember.setChecked(!saved.isEmpty());

        String registered =
                getIntent().getStringExtra("username");

        if (registered != null) {
            username.setText(registered);
        }

        connect.setOnClickListener(v ->
                verifierPermission(false));

        register.setOnClickListener(v ->
                verifierPermission(true));
    }

    // Autorisation du reseau local sur Android 17 et plus

    private void verifierPermission(boolean inscription) {

        if (Build.VERSION.SDK_INT >= 37
                && checkSelfPermission(LOCAL_NETWORK_PERMISSION)
                != PackageManager.PERMISSION_GRANTED) {

            openRegisterAfterPermission = inscription;

            requestPermissions(
                    new String[]{LOCAL_NETWORK_PERMISSION},
                    REQUEST_LOCAL_NETWORK
            );

            return;
        }

        if (inscription) {

            open(RegisterActivity.class);

        } else {

            login();
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            String[] permissions,
            int[] grantResults
    ) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if (requestCode == REQUEST_LOCAL_NETWORK) {

            if (grantResults.length > 0
                    && grantResults[0]
                    == PackageManager.PERMISSION_GRANTED) {

                if (openRegisterAfterPermission) {

                    open(RegisterActivity.class);

                } else {

                    login();
                }

            } else {

                message(
                        "Autorisez l'accès au réseau local "
                                + "pour communiquer avec le serveur."
                );
            }
        }
    }

    private void setFormEnabled(boolean enabled) {

        connect.setEnabled(enabled);
        register.setEnabled(enabled);
        username.setEnabled(enabled);
        password.setEnabled(enabled);
        remember.setEnabled(enabled);
    }

    private void login() {

        if (busy()) {
            return;
        }

        String name =
                username.getText().toString().trim();

        String secret =
                password.getText().toString();

        boolean keep =
                remember.isChecked();

        if (name.isEmpty() || secret.isEmpty()) {

            message(
                    "Veuillez remplir tous les champs."
            );

            return;
        }

        setFormEnabled(false);

        loading(true);

        try {

            AuthService.login(
                    name,
                    secret,

                    new ApiClient.Callback() {

                        @Override
                        public void onSuccess(String response) {

                            if (!alive()) {
                                return;
                            }

                            loading(false);

                            setFormEnabled(true);

                            try {

                                JSONObject json =
                                        new JSONObject(response);

                                User user = new User(
                                        json.getJSONObject("user")
                                );

                                if (!user.isManager()
                                        && !user.isClient()) {

                                    message(
                                            "Rôle utilisateur non reconnu."
                                    );

                                    return;
                                }

                                String access =
                                        json.getString("access");

                                String refresh =
                                        json.getString("refresh");

                                if (access.isEmpty()
                                        || refresh.isEmpty()) {

                                    message("Session invalide.");

                                    return;
                                }

                                SessionManager.saveSession(
                                        LoginActivity.this,
                                        user,
                                        access,
                                        refresh,
                                        keep
                                );

                                password.setText("");

                                Class<?> screen =
                                        user.isManager()
                                                ? DashboardActivity.class
                                                : ClientHomeActivity.class;

                                Intent intent = new Intent(
                                        LoginActivity.this,
                                        screen
                                );

                                intent.putExtra(
                                        "username",
                                        user.getUsername()
                                );

                                intent.addFlags(
                                        Intent.FLAG_ACTIVITY_NEW_TASK
                                                | Intent.FLAG_ACTIVITY_CLEAR_TASK
                                );

                                startActivity(intent);

                                finish();

                            } catch (Exception e) {

                                message(
                                        "Réponse de connexion invalide."
                                );
                            }
                        }

                        @Override
                        public void onError(
                                int status,
                                String body
                        ) {

                            if (!alive()) {
                                return;
                            }

                            loading(false);

                            setFormEnabled(true);

                            if (status == 401 || status == 400) {

                                message(
                                        "Identifiant ou mot de passe incorrect."
                                );

                            } else {

                                showError(status, body);
                            }
                        }
                    }
            );

        } catch (Exception e) {

            loading(false);

            setFormEnabled(true);

            message(
                    "Impossible de préparer la connexion."
            );
        }
    }
}