package com.hotelbooking.activities.admin;

// Responsable : CHEIKH Mahmoud
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ListView;
import android.widget.Spinner;
import androidx.appcompat.widget.PopupMenu;
import com.hotelbooking.R;
import com.hotelbooking.adapters.ReservationAdapter;
import com.hotelbooking.models.Reservation;
import com.hotelbooking.utils.PredictionIndex;
import com.hotelbooking.utils.ScreenActivity;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class ReservationsActivity extends ScreenActivity {
    private final List<Reservation> all = new ArrayList<>();
    private final List<Reservation> visible = new ArrayList<>();
    private ReservationAdapter adapter;
    private Spinner risk;
    private int hotelId;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!setup(R.layout.activity_reservations, "manager")) return;
        hotelId = getIntent().getIntExtra("hotel_id", 0);
        risk = findViewById(R.id.resRisk);
        spinner(risk, Arrays.asList("Tous", "Élevé", "Moyen",
                "Faible", "Non prédit", "Risque indisponible"));
        ListView listView = findViewById(R.id.resList);
        adapter = new ReservationAdapter(this, visible, true);
        listView.setAdapter(adapter);
        listView.setEmptyView(findViewById(R.id.resEmpty));
        findViewById(R.id.resFilter).setOnClickListener(v -> filter());
        findViewById(R.id.resRefresh).setOnClickListener(v -> {
            if (!busy()) load();
        });
        findViewById(R.id.resBack).setOnClickListener(v -> finish());
        listView.setOnItemClickListener((p, v, pos, id) ->
                detail(visible.get(pos)));
        listView.setOnItemLongClickListener((p, view, pos, id) -> {
            Reservation r = visible.get(pos);
            PopupMenu menu = new PopupMenu(this, view);
            menu.inflate(R.menu.popup_reservation);
            menu.getMenu().findItem(R.id.popupConfirm)
                    .setVisible("pending".equals(r.getStatus()));
            menu.getMenu().findItem(R.id.popupCancel)
                    .setVisible(r.isActive());
            menu.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == R.id.popupDetail) detail(r);
                else if (item.getItemId() == R.id.popupConfirm) change(r, "confirmed");
                else if (item.getItemId() == R.id.popupCancel) change(r, "canceled");
                else return false;
                return true;
            });
            menu.show();
            return true;
        });
    }

    @Override protected void onResume() {
        super.onResume();
        if (alive() && !busy()) load();
    }

    private void load() {
        String query = hotelId == 0 ? "" : "?hotel=" + hotelId;
        list("reservations/" + query, rows -> {
            all.clear();
            for (JSONObject row : rows) {
                Reservation reservation = new Reservation(row);
                reservation.setRisk("unavailable");
                all.add(reservation);
            }
            filter();
            list("predictions/", predictions -> {
                Map<Integer, JSONObject> latest = PredictionIndex.latest(predictions);
                for (Reservation r : all) {
                    JSONObject p = latest.get(r.getId());
                    r.setRisk(p == null ? "unknown" : p.optString("risk_level", "unknown"));
                }
                filter();
            });
        });
    }

    private void filter() {
        String[] values = {"all", "high", "medium", "low", "unknown", "unavailable"};
        int position = risk.getSelectedItemPosition();
        String selected = values[Math.max(0, position)];
        visible.clear();
        for (Reservation r : all) {
            if ("all".equals(selected) || selected.equals(r.getRisk())) {
                visible.add(r);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void detail(Reservation r) {
        Intent i = new Intent(this, DetailReservationActivity.class);
        i.putExtra("booking_id", r.getId());
        startActivity(i);
    }

    private void change(Reservation r, String newStatus) {
        if (busy()) return;
        new AlertDialog.Builder(this)
                .setMessage("Modifier la réservation #" + r.getId() + " ?")
                .setNegativeButton("Retour", null)
                .setPositiveButton("Confirmer", (d, w) -> {
                    request("PATCH", "reservations/" + r.getId() + "/status/",
                            object("status", newStatus), response -> {
                                message("Statut actualisé.");
                                load();
                            });
                }).show();
    }
}
