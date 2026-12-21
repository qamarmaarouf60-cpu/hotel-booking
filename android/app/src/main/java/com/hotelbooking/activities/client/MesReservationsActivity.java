package com.hotelbooking.activities.client;

// Responsable : CHEIKH Mahmoud
import android.app.AlertDialog;
import android.os.Bundle;
import android.widget.ListView;
import com.hotelbooking.R;
import com.hotelbooking.adapters.ReservationAdapter;
import com.hotelbooking.models.Reservation;
import com.hotelbooking.utils.ScreenActivity;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class MesReservationsActivity extends ScreenActivity {
    private final List<Reservation> rows = new ArrayList<>();
    private ReservationAdapter adapter;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!setup(R.layout.activity_mes_reservations, "client")) return;
        ListView list = findViewById(R.id.myList);
        adapter = new ReservationAdapter(this, rows, false);
        list.setAdapter(adapter);
        list.setEmptyView(findViewById(R.id.myEmpty));
        list.setOnItemClickListener((p, v, pos, id) -> detail(rows.get(pos)));
        findViewById(R.id.myRefresh).setOnClickListener(v -> {
            if (!busy()) load();
        });
        findViewById(R.id.myBack).setOnClickListener(v -> finish());
    }

    @Override protected void onResume() {
        super.onResume();
        if (alive() && !busy()) load();
    }

    private void load() {
        list("reservations/", results -> {
            rows.clear();
            for (JSONObject item : results) rows.add(new Reservation(item));
            adapter.notifyDataSetChanged();
        });
    }

    private void detail(Reservation reservation) {
        if (busy()) return;
        request("GET", "reservations/" + reservation.getId() + "/", null,
                response -> {
                    JSONObject data = (JSONObject) response;
                    Reservation r = new Reservation(data);
                    AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                            .setTitle("Réservation #" + r.getId())
                            .setMessage(r.getHotel() + "\nChambre " + r.getRoom()
                                    + "\n" + r.getArrival() + " → " + r.getDeparture()
                                    + "\nStatut : " + status(r.getStatus())
                                    + "\nTotal : " + r.getPrice())
                            .setNegativeButton("Fermer", null);
                    if (r.isActive()) {
                        dialog.setPositiveButton("Annuler", (d, w) -> cancel(r));
                    }
                    dialog.show();
                });
    }

    private void cancel(Reservation reservation) {
        new AlertDialog.Builder(this).setTitle("Annulation")
                .setMessage("Annuler définitivement cette réservation ?")
                .setNegativeButton("Retour", null)
                .setPositiveButton("Confirmer", (d, w) -> request("POST",
                        "reservations/" + reservation.getId() + "/cancel/",
                        new JSONObject(), response -> {
                            message("Réservation annulée.");
                            load();
                        })).show();
    }
}
