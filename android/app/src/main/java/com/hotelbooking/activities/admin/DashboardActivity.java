package com.hotelbooking.activities.admin;

// Responsable : CHEIKH Mahmoud
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.appcompat.widget.Toolbar;
import com.hotelbooking.R;
import com.hotelbooking.utils.PredictionIndex;
import com.hotelbooking.utils.ScreenActivity;
import com.hotelbooking.utils.SessionManager;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DashboardActivity extends ScreenActivity {
    private Spinner hotels;
    private final List<Integer> ids = new ArrayList<>();
    private int selectedHotel;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!setup(R.layout.activity_dashboard, "manager")) return;
        hotels = findViewById(R.id.dashboardHotel);
        TextView welcome = findViewById(R.id.dashboardWelcome);
        welcome.setText("Bienvenue, " + SessionManager.getUser().getFullName());
        Toolbar toolbar = findViewById(R.id.dashboardToolbar);
        toolbar.inflateMenu(R.menu.menu_dashboard);
        toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menuStats) go(StatistiquesActivity.class);
            else if (id == R.id.menuAbout) {
                new AlertDialog.Builder(this).setTitle("Smart-Booking")
                        .setMessage("Gestion et prédiction des réservations.")
                        .setPositiveButton("OK", null).show();
            } else if (id == R.id.menuLogout) confirmLogout();
            else return false;
            return true;
        });
        findViewById(R.id.dashboardRefresh).setOnClickListener(v -> {
            if (!busy()) refresh();
        });
        findViewById(R.id.dashboardPredict).setOnClickListener(v ->
                go(PredictionActivity.class));
        findViewById(R.id.dashboardReservations).setOnClickListener(v ->
                go(ReservationsActivity.class));
        findViewById(R.id.dashboardStats).setOnClickListener(v ->
                go(StatistiquesActivity.class));
        List<String> labels = new ArrayList<>();
        labels.add("Tous les hôtels");
        ids.add(0);
        spinner(hotels, labels);
        list("hotels/", rows -> {
            for (JSONObject row : rows) {
                ids.add(row.getInt("id"));
                labels.add(row.optString("name"));
            }
            spinner(hotels, labels);
            refresh();
        }, this::refresh);
    }

    private int hotelId() {
        int position = hotels.getSelectedItemPosition();
        return position >= 0 && position < ids.size() ? ids.get(position) : 0;
    }

    private void go(Class<?> destination) {
        if (busy()) return;
        Intent i = new Intent(this, destination);
        i.putExtra("hotel_id", hotelId());
        startActivity(i);
    }

    private void put(int id, String value) {
        ((TextView) findViewById(id)).setText(value);
    }

    private void refresh() {
        selectedHotel = hotelId();
        String query = selectedHotel == 0 ? "" : "?hotel=" + selectedHotel;
        put(R.id.metricRisk, "…");
        request("GET", "dashboard/" + query, null, response -> {
            JSONObject j = (JSONObject) response;
            put(R.id.metricTotal, j.optString("total_reservations", "0"));
            put(R.id.metricCancel, j.optString("cancellation_rate", "0") + " %");
            put(R.id.metricPending, j.optString("pending_reservations", "0"));
        });
        list("reservations/" + query, bookings -> {
            list("predictions/", predictions -> {
                Map<Integer, JSONObject> latest = PredictionIndex.latest(predictions);
                int high = 0;
                for (JSONObject r : bookings) {
                    JSONObject p = latest.get(r.optInt("id"));
                    String s = r.optString("status");
                    if (p != null && "high".equals(p.optString("risk_level"))
                            && ("pending".equals(s) || "confirmed".equals(s))) {
                        high++;
                    }
                }
                put(R.id.metricRisk, String.valueOf(high));
            }, () -> put(R.id.metricRisk, "Indisponible"));
        }, () -> put(R.id.metricRisk, "Indisponible"));
    }

    private boolean firstResume = true;
    @Override protected void onResume() {
        super.onResume();
        if (firstResume) { firstResume = false; return; }
        if (alive() && !busy()) refresh();
    }
}
