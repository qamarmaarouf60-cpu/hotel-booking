package com.hotelbooking.activities.admin;

// Responsable : CHEIKH Mahmoud
import android.os.Bundle;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import com.hotelbooking.R;
import com.hotelbooking.utils.ScreenActivity;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class StatistiquesActivity extends ScreenActivity {
    private Spinner hotels, years;
    private TableLayout table;
    private final List<Integer> ids = new ArrayList<>();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!setup(R.layout.activity_statistiques, "manager")) return;
        hotels = findViewById(R.id.statsHotel);
        years = findViewById(R.id.statsYear);
        table = findViewById(R.id.statsTable);
        List<String> yearLabels = new ArrayList<>();
        int current = Calendar.getInstance().get(Calendar.YEAR);
        for (int i = 0; i < 6; i++) yearLabels.add(String.valueOf(current - i));
        yearLabels.add("2017");
        yearLabels.add("2016");
        yearLabels.add("2015");
        spinner(years, yearLabels);
        List<String> labels = new ArrayList<>();
        ids.add(0);
        labels.add("Tous les hôtels");
        spinner(hotels, labels);
        findViewById(R.id.statsBack).setOnClickListener(v -> finish());
        findViewById(R.id.statsRefresh).setOnClickListener(v -> {
            if (!busy()) load();
        });
        list("hotels/", rows -> {
            for (JSONObject row : rows) {
                ids.add(row.getInt("id"));
                labels.add(row.optString("name"));
            }
            spinner(hotels, labels);
            int pos = ids.indexOf(getIntent().getIntExtra("hotel_id", 0));
            hotels.setSelection(Math.max(0, pos));
            load();
        }, this::load);
    }

    private void load() {
        int pos = Math.max(0, hotels.getSelectedItemPosition());
        int hotel = ids.get(pos);
        String path = "statistics/monthly/?year=" + years.getSelectedItem()
                + (hotel == 0 ? "" : "&hotel=" + hotel);
        request("GET", path, null, response -> {
            JSONObject json = (JSONObject) response;
            JSONArray months = json.getJSONArray("monthly_statistics");
            table.removeAllViews();
            row(true, "Mois", "Total", "Annulées", "Taux");
            for (int i = 0; i < months.length(); i++) {
                JSONObject m = months.getJSONObject(i);
                row(false, m.optString("month_name"),
                        m.optString("total_reservations"),
                        m.optString("canceled"),
                        m.optString("cancellation_rate") + "%");
            }
            ((TextView) findViewById(R.id.statsTotal)).setText(
                    "Réservations : " + json.optString("total_reservations"));
        });
    }

    private void row(boolean header, String... values) {
        TableRow r = new TableRow(this);
        for (String value : values) {
            TextView cell = new TextView(this);
            cell.setText(value);
            cell.setPadding(10, 12, 10, 12);
            cell.setTextColor(getColor(header ? R.color.sb_white : R.color.sb_primary));
            if (header) cell.setBackgroundColor(getColor(R.color.sb_primary));
            r.addView(cell);
        }
        table.addView(r);
    }
}
