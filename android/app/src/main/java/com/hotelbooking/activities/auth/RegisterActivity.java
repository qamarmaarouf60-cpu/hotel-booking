package com.hotelbooking.activities.auth;

// Responsable : MOUNTASSIR Ikram
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import com.hotelbooking.R;
import com.hotelbooking.api.ApiClient;
import com.hotelbooking.api.AuthService;
import com.hotelbooking.utils.ScreenActivity;
import org.json.JSONObject;

public class RegisterActivity extends ScreenActivity {
    private Button register;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setup(R.layout.activity_register, null);
        register = findViewById(R.id.btnCreateAccount);
        register.setOnClickListener(v -> create());
        findViewById(R.id.btnBackLogin).setOnClickListener(v -> finish());
    }

    private String text(int id) {
        return ((EditText) findViewById(id)).getText().toString().trim();
    }

    private void create() {
        if (busy()) return;
        String username = text(R.id.regUsername);
        String email = text(R.id.regEmail);
        String first = text(R.id.regFirstName);
        String last = text(R.id.regLastName);
        String phone = text(R.id.regPhone);
        String password = ((EditText) findViewById(R.id.regPassword))
                .getText().toString();
        String confirmation = ((EditText) findViewById(R.id.regConfirm))
                .getText().toString();

        if (username.isEmpty() || email.isEmpty() || first.isEmpty()
                || last.isEmpty() || phone.isEmpty() || password.isEmpty()) {
            message("Veuillez remplir tous les champs.");
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            message("Adresse e-mail invalide.");
            return;
        }
        if (password.length() < 8 || !password.equals(confirmation)) {
            message("Le mot de passe doit avoir au moins 8 caractères "
                    + "et correspondre à la confirmation.");
            return;
        }

        try {
            JSONObject json = new JSONObject();
            json.put("username", username);
            json.put("email", email);
            json.put("first_name", first);
            json.put("last_name", last);
            json.put("phone", phone);
            json.put("password", password);
            json.put("password_confirm", confirmation);
            loading(true);
            register.setEnabled(false);
            AuthService.register(json, new ApiClient.Callback() {
                @Override public void onSuccess(String response) {
                    if (!alive()) return;
                    loading(false);
                    message("Compte créé. Connectez-vous.");
                    Intent i = new Intent(RegisterActivity.this, LoginActivity.class);
                    i.putExtra("username", username);
                    i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP
                            | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                    finish();
                }
                @Override public void onError(int status, String response) {
                    if (!alive()) return;
                    loading(false);
                    register.setEnabled(true);
                    if (status == 400) {
                        try {
                            JSONObject errors = new JSONObject(response);
                            message(errors.toString());
                        } catch (Exception e) {
                            message("Inscription refusée. Vérifiez les champs.");
                        }
                    } else {
                        showError(status, response);
                    }
                }
            });
        } catch (Exception e) {
            register.setEnabled(true);
            if (busy()) loading(false);
            message("Impossible de préparer l'inscription.");
        }
    }
}
