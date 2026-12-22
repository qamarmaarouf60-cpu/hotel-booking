package com.hotelbooking.activities.admin;

// Responsable : CHEIKH Mahmoud

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.hotelbooking.R;
import com.hotelbooking.utils.ScreenActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class PredictionActivity extends ScreenActivity {

    private Spinner reservations, models;
    private TextView automatic;
    private LinearLayout fields;

    private final List<Integer> bookingIds = new ArrayList<>();
    private final List<String> modelIds = new ArrayList<>();
    private final Map<String, EditText> inputs = new LinkedHashMap<>();

    private JSONObject autoData;
    private int loadedId = -1;

    private final Set<String> decimal = new HashSet<>(Arrays.asList(
            "adr",
            "temp_max",
            "precip_sum",
            "wind_mean",
            "cloud_mean"
    ));

    private final Set<String> integer = new HashSet<>(Arrays.asList(
            "lead_time",
            "arrival_date_week_number",
            "stays_in_weekend_nights",
            "stays_in_week_nights",
            "adults",
            "children",
            "babies",
            "is_repeated_guest",
            "previous_cancellations",
            "previous_bookings_not_canceled",
            "agent",
            "company",
            "required_car_parking_spaces",
            "total_of_special_requests",
            "arrival_dayofweek",
            "arrival_month"
    ));

    @Override
    protected void onCreate(Bundle state) {

        super.onCreate(state);

        if (!setup(R.layout.activity_prediction, "manager")) {
            return;
        }

        reservations = findViewById(R.id.predReservation);
        models = findViewById(R.id.predModel);
        automatic = findViewById(R.id.predAutomatic);
        fields = findViewById(R.id.predFields);

        // Navigation

        findViewById(R.id.predBack)
                .setOnClickListener(v -> finish());

        findViewById(R.id.predPrepare)
                .setOnClickListener(v -> {
                    if (!busy()) {
                        prepare();
                    }
                });

        findViewById(R.id.predRun)
                .setOnClickListener(v -> predict());

        // Chargement des réservations actives

        List<String> bookingLabels = new ArrayList<>();

        int hotel = getIntent().getIntExtra("hotel_id", 0);

        String query = hotel == 0
                ? ""
                : "?hotel=" + hotel;

        list("reservations/" + query, rows -> {

            for (JSONObject r : rows) {

                String status = r.optString("status");

                if (!"pending".equals(status)
                        && !"confirmed".equals(status)) {
                    continue;
                }

                bookingIds.add(r.getInt("id"));

                bookingLabels.add(
                        "#" + r.optString("id")
                                + " - " + r.optString("hotel_name")
                                + " - " + r.optString("arrival_date")
                );
            }

            spinner(reservations, bookingLabels);

            int pos = bookingIds.indexOf(
                    getIntent().getIntExtra("booking_id", -1)
            );

            if (pos >= 0) {
                reservations.setSelection(pos);
            }

            if (!bookingIds.isEmpty()) {
                prepare();
            } else {
                automatic.setText(
                        "Aucune réservation active."
                );
            }
        });

        // Chargement des modèles ML disponibles

        list("predictions/models/", rows -> {

            List<String> labels = new ArrayList<>();

            for (JSONObject r : rows) {

                if (!r.optBoolean("available", false)) {
                    continue;
                }

                String name = r.optString("name");

                if (name.isEmpty()) {
                    continue;
                }

                modelIds.add(name);

                labels.add(
                        r.optString("label", name)
                );
            }

            spinner(models, labels);

            // Sélection de Gradient Boosting par défaut

            int defaultPosition = modelIds.indexOf(
                    "gradient_boosting"
            );

            if (defaultPosition >= 0) {
                models.setSelection(defaultPosition);
            }

            if (modelIds.isEmpty()) {
                message("Aucun modèle disponible.");
            }
        });
    }

    // Préparation des variables de la réservation

    private void prepare() {

        int pos = reservations.getSelectedItemPosition();

        if (pos < 0 || pos >= bookingIds.size()) {
            return;
        }

        int id = bookingIds.get(pos);

        loadedId = -1;
        autoData = null;

        fields.removeAllViews();
        inputs.clear();

        request(
                "GET",
                "predictions/reservations/" + id + "/features/",
                null,
                response -> {

                    JSONObject j = (JSONObject) response;

                    autoData = j.getJSONObject(
                            "automatic_features"
                    );

                    JSONArray missing = j.getJSONArray(
                            "missing_fields"
                    );

                    loadedId = id;

                    automatic.setText(
                            j.optString("completed_features")
                                    + "/"
                                    + j.optString("total_features")
                                    + " variables automatiques."
                                    + " Complétez les champs ci-dessous."
                    );

                    // Création dynamique des champs manquants

                    for (int i = 0; i < missing.length(); i++) {

                        String name = missing.getString(i);

                        EditText edit = new EditText(this);

                        edit.setHint(name);
                        edit.setSingleLine(true);

                        if (integer.contains(name)) {

                            edit.setInputType(
                                    InputType.TYPE_CLASS_NUMBER
                            );

                        } else if (decimal.contains(name)) {

                            edit.setInputType(
                                    InputType.TYPE_CLASS_NUMBER
                                            | InputType.TYPE_NUMBER_FLAG_DECIMAL
                                            | InputType.TYPE_NUMBER_FLAG_SIGNED
                            );
                        }

                        fields.addView(edit);

                        inputs.put(name, edit);
                    }
                }
        );
    }

    // Exécution de la prédiction

    private void predict() {

        if (busy()) {
            return;
        }

        int bookingPos = reservations.getSelectedItemPosition();
        int modelPos = models.getSelectedItemPosition();

        // Vérification de la réservation et du modèle

        if (bookingPos < 0
                || bookingPos >= bookingIds.size()
                || modelPos < 0
                || modelPos >= modelIds.size()) {

            message(
                    "Sélectionnez une réservation "
                            + "et un modèle disponible."
            );

            return;
        }

        int id = bookingIds.get(bookingPos);

        if (id != loadedId || autoData == null) {

            message(
                    "Préparez d'abord les variables "
                            + "de cette réservation."
            );

            return;
        }

        try {

            JSONObject data = new JSONObject();

            // Récupération des variables saisies

            for (Map.Entry<String, EditText> entry
                    : inputs.entrySet()) {

                String name = entry.getKey();

                String value = entry.getValue()
                        .getText()
                        .toString()
                        .trim();

                if (value.isEmpty()) {

                    entry.getValue().setError("Champ requis");

                    return;
                }

                if (integer.contains(name)) {

                    data.put(
                            name,
                            Integer.parseInt(value)
                    );

                } else if (decimal.contains(name)) {

                    double number = Double.parseDouble(
                            value.replace(',', '.')
                    );

                    if (Double.isNaN(number)
                            || Double.isInfinite(number)) {

                        throw new NumberFormatException();
                    }

                    data.put(name, number);

                } else {

                    data.put(name, value);
                }
            }

            // Le serializer exige un dictionnaire non vide,
            // même lorsque toutes les variables sont automatiques.

            if (data.length() == 0) {

                Iterator<String> keys = autoData.keys();

                while (keys.hasNext()) {

                    String key = keys.next();

                    Object value = autoData.opt(key);

                    if (value instanceof String
                            || value instanceof Number) {

                        data.put(key, value);

                        break;
                    }
                }
            }

            if (data.length() == 0) {

                message("Aucune variable disponible.");

                return;
            }

            // Construction des données envoyées à Django

            JSONObject payload = new JSONObject();

            payload.put(
                    "model_name",
                    modelIds.get(modelPos)
            );

            payload.put(
                    "input_data",
                    data
            );

            // Appel de l'API de prédiction

            request(
                    "POST",
                    "predictions/reservations/" + id + "/predict/",
                    payload,
                    response -> {

                        Intent intent = new Intent(
                                this,
                                ResultatActivity.class
                        );

                        intent.putExtra(
                                "booking_id",
                                id
                        );

                        intent.putExtra(
                                "prediction_json",
                                response.toString()
                        );

                        startActivity(intent);
                    }
            );

        } catch (Exception e) {

            message(
                    "Vérifiez le format des variables numériques."
            );
        }
    }
}