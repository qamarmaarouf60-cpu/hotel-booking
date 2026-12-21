package com.hotelbooking.activities.client;

// Responsable : CHEIKH Mahmoud
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import com.hotelbooking.R;
import com.hotelbooking.utils.ScreenActivity;
import com.hotelbooking.utils.SessionManager;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class ClientHomeActivity extends ScreenActivity {
    private final List<JSONObject> hotels = new ArrayList<>();
    private final List<String> labels = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!setup(R.layout.activity_client_home, "client")) return;
        ((TextView) findViewById(R.id.clientWelcome)).setText(
                "Bienvenue, " + SessionManager.getUser().getFullName());
        ListView list = findViewById(R.id.clientHotels);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels);
        list.setAdapter(adapter);
        list.setEmptyView(findViewById(R.id.clientEmpty));
        list.setOnItemClickListener((p, v, pos, id) -> choose(hotels.get(pos)));
        findViewById(R.id.clientRefresh).setOnClickListener(v -> {
            if (!busy()) load();
        });
        findViewById(R.id.clientBookings).setOnClickListener(v ->
                open(MesReservationsActivity.class));
        findViewById(R.id.clientLogout).setOnClickListener(v -> confirmLogout());
    }

    @Override protected void onResume() {
        super.onResume();
        if (alive() && !busy()) load();
    }

    private void load() {
        list("hotels/", rows -> {
            hotels.clear();
            labels.clear();
            hotels.addAll(rows);
            for (JSONObject h : rows) {
                labels.add(h.optString("name") + "\n"
                        + h.optString("city") + " • "
                        + h.optString("stars") + " étoiles");
            }
            adapter.notifyDataSetChanged();
        });
    }

    private void choose(JSONObject hotel) {
        new AlertDialog.Builder(this).setTitle(hotel.optString("name"))
                .setMessage(hotel.optString("city") + "\n"
                        + hotel.optString("address") + "\n\n"
                        + hotel.optString("description"))
                .setNegativeButton("Retour", null)
                .setPositiveButton("Voir les chambres", (d, w) -> {
                    Intent i = new Intent(this, BookingActivity.class);
                    i.putExtra("hotel_id", hotel.optInt("id"));
                    i.putExtra("hotel_name", hotel.optString("name"));
                    startActivity(i);
                }).show();
    }
}
