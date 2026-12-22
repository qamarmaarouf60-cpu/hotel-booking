package com.hotelbooking.activities.admin;

// Responsable : CHEIKH Mahmoud

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import com.hotelbooking.R;
import com.hotelbooking.utils.ScreenActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

public class StatistiquesActivity extends ScreenActivity {

    private Spinner hotels;
    private Spinner years;

    private TableLayout table;
    private TextView statsTotal;

    private final List<Integer> ids = new ArrayList<>();
    private final List<String> hotelNames = new ArrayList<>();

    private final String[] historicalTypes = {
            "",
            "City Hotel",
            "Resort Hotel"
    };

    private boolean historicalMode = false;

    private int initialHotelId;

    @Override
    protected void onCreate(Bundle state) {

        super.onCreate(state);

        if (!setup(R.layout.activity_statistiques, "manager")) {
            return;
        }

        hotels = findViewById(R.id.statsHotel);
        years = findViewById(R.id.statsYear);

        table = findViewById(R.id.statsTable);
        statsTotal = findViewById(R.id.statsTotal);

        initialHotelId = getIntent()
                .getIntExtra("hotel_id", 0);

        // Configuration des années disponibles

        List<String> yearLabels = new ArrayList<>();

        int current = Calendar.getInstance()
                .get(Calendar.YEAR);

        for (int i = 0; i < 6; i++) {

            int year = current - i;

            if (year != 2015
                    && year != 2016
                    && year != 2017) {

                yearLabels.add(String.valueOf(year));
            }
        }

        yearLabels.add("2017");
        yearLabels.add("2016");
        yearLabels.add("2015");

        spinner(years, yearLabels);

        // Configuration initiale des hôtels

        ids.add(0);
        hotelNames.add("Tous les hôtels");

        spinner(hotels, hotelNames);

        // Bouton Actualiser

        findViewById(R.id.statsRefresh)
                .setOnClickListener(v -> {

                    if (!busy()) {
                        load();
                    }
                });

        // Bouton Retour

        findViewById(R.id.statsBack)
                .setOnClickListener(v -> finish());

        // Adapter le filtre hôtel selon l'année choisie

        years.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id
                    ) {

                        boolean historical =
                                isHistoricalYear(getSelectedYear());

                        if (historical != historicalMode) {

                            historicalMode = historical;

                            configureHotels();
                        }

                        table.removeAllViews();

                        statsTotal.setText(
                                "Afficher les statistiques"
                        );
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent
                    ) {
                    }
                }
        );

        // Charger les hôtels depuis Django

        list("hotels/", rows -> {

            for (JSONObject row : rows) {

                ids.add(row.getInt("id"));

                hotelNames.add(
                        row.optString("name")
                );
            }

            historicalMode =
                    isHistoricalYear(getSelectedYear());

            configureHotels();

            load();

        }, this::load);
    }

    // Récupération de l'année sélectionnée

    private int getSelectedYear() {

        return Integer.parseInt(
                years.getSelectedItem().toString()
        );
    }

    // Vérification des années historiques

    private boolean isHistoricalYear(int year) {

        return year == 2015
                || year == 2016
                || year == 2017;
    }

    // Configuration du filtre hôtel

    private void configureHotels() {

        if (historicalMode) {

            // Types d'hôtels du dataset historique

            spinner(hotels, Arrays.asList(
                    "Tous les hôtels",
                    "City Hotel",
                    "Resort Hotel"
            ));

        } else {

            // Hôtels réellement enregistrés dans SQLite

            spinner(hotels, hotelNames);

            int position = ids.indexOf(initialHotelId);

            hotels.setSelection(
                    Math.max(0, position)
            );
        }
    }

    // Chargement des statistiques

    private void load() {

        if (busy()) {
            return;
        }

        int year = getSelectedYear();

        boolean historical = isHistoricalYear(year);

        int position = Math.max(
                0,
                hotels.getSelectedItemPosition()
        );

        String path;

        if (historical) {

            // Statistiques historiques et météorologiques

            path = "statistics/historical/?year=" + year;

            if (position > 0) {

                path += "&hotel_type="
                        + Uri.encode(
                                historicalTypes[position]
                        );
            }

        } else {

            // Statistiques des réservations SQLite

            int hotel = ids.get(position);

            path = "statistics/monthly/?year=" + year;

            if (hotel != 0) {

                path += "&hotel=" + hotel;
            }
        }

        hotels.setEnabled(false);
        years.setEnabled(false);

        table.removeAllViews();

        statsTotal.setText("Chargement des statistiques…");

        request("GET", path, null, response -> {

            JSONObject json = (JSONObject) response;

            JSONArray months =
                    json.getJSONArray("monthly_statistics");

            table.removeAllViews();

            // En-têtes du tableau

            if (historical) {

                row(
                        true,
                        "Mois",
                        "Total",
                        "Annulées",
                        "Taux",
                        "Temp. (°C)",
                        "Pluie (mm/j)"
                );

            } else {

                row(
                        true,
                        "Mois",
                        "Total",
                        "Annulées",
                        "Taux"
                );
            }

            // Affichage des statistiques mensuelles

            for (int i = 0; i < months.length(); i++) {

                JSONObject month = months.getJSONObject(i);

                String monthName =
                        month.optString("month_name");

                String total =
                        month.optString("total_reservations");

                String canceled =
                        month.optString("canceled");

                String rate = month.isNull("cancellation_rate")
                        ? "—"
                        : month.optString("cancellation_rate") + " %";

                if (historical) {

                    String temperature =
                            month.isNull("temperature_mean")
                                    ? "—"
                                    : month.optString("temperature_mean");

                    String precipitation =
                            month.isNull("precipitation_mean")
                                    ? "—"
                                    : month.optString("precipitation_mean");

                    row(
                            false,
                            monthName,
                            total,
                            canceled,
                            rate,
                            temperature,
                            precipitation
                    );

                } else {

                    row(
                            false,
                            monthName,
                            total,
                            canceled,
                            rate
                    );
                }
            }

            // Affichage de la source et du total annuel

            String source = historical
                    ? "Historique et météo"
                    : "Réservations de l'application";

            statsTotal.setText(
                    source
                            + " — " + year
                            + "\nRéservations : "
                            + json.optString("total_reservations")
            );

            hotels.setEnabled(true);
            years.setEnabled(true);

        }, () -> {

            statsTotal.setText(
                    "Statistiques indisponibles"
            );

            hotels.setEnabled(true);
            years.setEnabled(true);
        });
    }

    // Création dynamique d'une ligne du TableLayout

    private void row(boolean header, String... values) {

        TableRow tableRow = new TableRow(this);

        for (String value : values) {

            TextView cell = new TextView(this);

            cell.setText(value);

            cell.setPadding(
                    10,
                    12,
                    10,
                    12
            );

            cell.setTextColor(
                    getColor(
                            header
                                    ? R.color.sb_white
                                    : R.color.sb_primary
                    )
            );

            if (header) {

                cell.setBackgroundColor(
                        getColor(R.color.sb_primary)
                );

                cell.setTypeface(
                        null,
                        android.graphics.Typeface.BOLD
                );
            }

            tableRow.addView(cell);
        }

        table.addView(tableRow);
    }
}