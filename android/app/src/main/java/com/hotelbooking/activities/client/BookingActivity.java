package com.hotelbooking.activities.client;

// Responsable : CHEIKH Mahmoud
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import com.hotelbooking.R;
import com.hotelbooking.utils.ScreenActivity;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class BookingActivity extends ScreenActivity {
    private int hotelId;
    private Button arrival, departure;
    private Spinner rooms, deposit;
    private final List<JSONObject> available = new ArrayList<>();
    private String signature = "";
    private String dateArrival = "", dateDeparture = "";
    private final String[] depositValues = {
            "No Deposit", "Non Refund", "Refundable"};

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!setup(R.layout.activity_booking, "client")) return;
        hotelId = getIntent().getIntExtra("hotel_id", -1);
        if (hotelId <= 0) { message("Hôtel inconnu."); finish(); return; }
        ((TextView) findViewById(R.id.bookingTitle)).setText(
                getIntent().getStringExtra("hotel_name"));
        arrival = findViewById(R.id.bookingArrival);
        departure = findViewById(R.id.bookingDeparture);
        rooms = findViewById(R.id.bookingRoom);
        deposit = findViewById(R.id.bookingDeposit);
        spinner(deposit, Arrays.asList("Sans acompte", "Non remboursable",
                "Remboursable"));
        spinner(rooms, new ArrayList<>());
        arrival.setOnClickListener(v -> pick(true));
        departure.setOnClickListener(v -> pick(false));
        findViewById(R.id.bookingAvailable).setOnClickListener(v -> search());
        findViewById(R.id.bookingSubmit).setOnClickListener(v -> reserve());
        findViewById(R.id.bookingBack).setOnClickListener(v -> finish());
    }

    private void pick(boolean isArrival) {
        Calendar date = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
            String value = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
            if (isArrival) { dateArrival = value; arrival.setText(value); }
            else { dateDeparture = value; departure.setText(value); }
            signature = "";
            available.clear();
            spinner(rooms, new ArrayList<>());
        }, date.get(Calendar.YEAR), date.get(Calendar.MONTH),
                date.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMinDate(System.currentTimeMillis());
        dialog.show();
    }

    private int number(int id) {
        int v = Integer.parseInt(((EditText) findViewById(id))
                .getText().toString().trim());
        if (v < 0 || v > 999) throw new NumberFormatException();
        return v;
    }

    private int totalGuests() {
        int adults = number(R.id.bookingAdults);
        if (adults < 1) throw new NumberFormatException();
        return adults + number(R.id.bookingChildren) + number(R.id.bookingBabies);
    }

    private String currentSignature() {
        if (dateArrival.isEmpty() || dateDeparture.isEmpty()
                || dateDeparture.compareTo(dateArrival) <= 0) {
            message("Le départ doit être après l'arrivée.");
            return null;
        }
        try {
            return dateArrival + "|" + dateDeparture + "|" + totalGuests();
        } catch (Exception e) {
            message("Vérifiez le nombre de voyageurs (au moins un adulte).");
            return null;
        }
    }

    private void search() {
        if (busy()) return;
        String s = currentSignature();
        if (s == null) return;
        signature = "";
        available.clear();
        spinner(rooms, new ArrayList<>());
        String path = "hotels/" + hotelId + "/available-rooms/?arrival_date="
                + dateArrival + "&departure_date=" + dateDeparture
                + "&guests=" + totalGuests();
        list(path, results -> {
            available.addAll(results);
            List<String> labels = new ArrayList<>();
            for (JSONObject room : available) {
                labels.add("Chambre " + room.optString("number") + " • "
                        + room.optString("room_type") + " • "
                        + room.optString("price_per_night") + " / nuit");
            }
            spinner(rooms, labels);
            signature = s;
            if (available.isEmpty()) message("Aucune chambre disponible.");
        });
    }

    private void reserve() {
        if (busy()) return;
        String s = currentSignature();
        if (s == null) return;
        int pos = rooms.getSelectedItemPosition();
        if (!s.equals(signature) || pos < 0 || pos >= available.size()) {
            message("Vérifiez d'abord les disponibilités.");
            return;
        }
        try {
            JSONObject room = available.get(pos);
            JSONObject data = new JSONObject();
            data.put("room", room.getInt("id"));
            data.put("arrival_date", dateArrival);
            data.put("departure_date", dateDeparture);
            data.put("adults", number(R.id.bookingAdults));
            data.put("children", number(R.id.bookingChildren));
            data.put("babies", number(R.id.bookingBabies));
            data.put("deposit_type", depositValues[deposit.getSelectedItemPosition()]);
            data.put("parking_required",
                    ((CheckBox) findViewById(R.id.bookingParking)).isChecked());
            data.put("special_requests", ((EditText) findViewById(R.id.bookingRequests))
                    .getText().toString().trim());
            new AlertDialog.Builder(this).setTitle("Confirmer la réservation")
                    .setMessage("Chambre " + room.optString("number") + "\n"
                            + dateArrival + " → " + dateDeparture + "\n"
                            + "Le serveur calculera le prix total.")
                    .setNegativeButton("Retour", null)
                    .setPositiveButton("Réserver", (d, w) -> request("POST",
                            "reservations/create/", data, response -> {
                                JSONObject r = (JSONObject) response;
                                message("Réservation #" + r.optString("id")
                                        + " créée. Total : " + r.optString("total_price"));
                                open(MesReservationsActivity.class);
                                finish();
                            })).show();
        } catch (Exception e) { message("Vérifiez le formulaire."); }
    }
}
