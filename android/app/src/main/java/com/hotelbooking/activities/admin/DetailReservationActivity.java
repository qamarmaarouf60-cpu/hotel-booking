package com.hotelbooking.activities.admin;

// Responsable : CHEIKH Mahmoud
import android.Manifest;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import com.hotelbooking.R;
import com.hotelbooking.receivers.ReminderReceiver;
import com.hotelbooking.utils.ScreenActivity;
import org.json.JSONObject;
import java.util.Calendar;

public class DetailReservationActivity extends ScreenActivity {
    private int id;
    private JSONObject booking;
    private TableLayout table;
    private TextView risk;
    private Calendar reminder;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!setup(R.layout.activity_detail_reservation, "manager")) return;
        id = getIntent().getIntExtra("booking_id", -1);
        if (id <= 0) { message("Réservation inconnue."); finish(); return; }
        table = findViewById(R.id.detailTable);
        risk = findViewById(R.id.detailRisk);
        findViewById(R.id.detailBack).setOnClickListener(v -> finish());
        findViewById(R.id.detailConfirm).setOnClickListener(v -> change("confirmed"));
        findViewById(R.id.detailCancel).setOnClickListener(v -> change("canceled"));
        findViewById(R.id.detailComplete).setOnClickListener(v -> change("completed"));
        findViewById(R.id.detailPredict).setOnClickListener(v -> {
            Intent i = new Intent(this, PredictionActivity.class);
            i.putExtra("booking_id", id);
            startActivity(i);
        });
        findViewById(R.id.detailCall).setOnClickListener(v -> dial());
        findViewById(R.id.detailReminder).setOnClickListener(v -> chooseReminder());
    }

    @Override protected void onResume() {
        super.onResume();
        if (alive() && id > 0 && !busy()) load();
    }

    private void row(String label, String value) {
        TableRow r = new TableRow(this);
        TextView a = new TextView(this);
        TextView b = new TextView(this);
        a.setText(label + "  ");
        a.setTextColor(getColor(R.color.sb_text_secondary));
        b.setText(value);
        b.setTextColor(getColor(R.color.sb_text_primary));
        r.setPadding(0, 8, 0, 8);
        r.addView(a, new TableRow.LayoutParams(0, -2, 1f));
        r.addView(b, new TableRow.LayoutParams(0, -2, 1f));
        table.addView(r);
    }

    private void load() {
        request("GET", "reservations/" + id + "/", null, response -> {
            booking = (JSONObject) response;
            table.removeAllViews();
            row("Réservation", "#" + id);
            row("Client", booking.optString("username"));
            row("Hôtel", booking.optString("hotel_name"));
            row("Chambre", booking.optString("room_number"));
            row("Arrivée", booking.optString("arrival_date"));
            row("Départ", booking.optString("departure_date"));
            row("Nuits", booking.optString("number_of_nights"));
            row("Adultes", booking.optString("adults"));
            row("Enfants", booking.optString("children"));
            row("Bébés", booking.optString("babies"));
            row("Dépôt", booking.optString("deposit_type"));
            row("Parking", booking.optBoolean("parking_required") ? "Oui" : "Non");
            row("Demandes", booking.optString("special_requests"));
            row("Total", booking.optString("total_price"));
            String status = booking.optString("status");
            row("Statut", status(status));
            boolean pending = "pending".equals(status);
            boolean confirmed = "confirmed".equals(status);
            findViewById(R.id.detailConfirm).setEnabled(pending);
            findViewById(R.id.detailCancel).setEnabled(pending || confirmed);
            findViewById(R.id.detailComplete).setEnabled(confirmed);
            findViewById(R.id.detailPredict).setEnabled(pending || confirmed);
        });
        risk.setText("Chargement du risque…");
        request("GET", "predictions/reservations/" + id + "/history/",
                null, response -> {
                    JSONObject p = ((JSONObject) response)
                            .optJSONObject("latest_prediction");
                    risk.setText(p == null ? "Aucune prédiction"
                            : p.optString("risk_label") + " • "
                            + p.optString("probability_percentage") + " %");
                }, () -> risk.setText("Risque indisponible"));
    }

    private void change(String next) {
        if (booking == null || busy()) return;
        new AlertDialog.Builder(this).setMessage("Confirmer le changement de statut ?")
                .setNegativeButton("Retour", null)
                .setPositiveButton("Confirmer", (d, w) -> request("PATCH",
                        "reservations/" + id + "/status/", object("status", next),
                        result -> { message("Statut actualisé."); load(); })).show();
    }

    private void dial() {
        // L'API réservation ne fournit pas le téléphone du client.
        EditText phone = new EditText(this);
        phone.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        phone.setHint("Téléphone du client");
        new AlertDialog.Builder(this).setTitle("Appeler le client")
                .setView(phone).setNegativeButton("Retour", null)
                .setPositiveButton("Ouvrir le composeur", (d, w) -> {
                    String value = phone.getText().toString().trim();
                    if (value.isEmpty()) { message("Téléphone requis."); return; }
                    try {
                        startActivity(new Intent(Intent.ACTION_DIAL,
                                Uri.fromParts("tel", value, null)));
                    } catch (Exception e) { message("Composeur indisponible."); }
                }).show();
    }

    private void chooseReminder() {
        Calendar date = Calendar.getInstance();
        DatePickerDialog picker = new DatePickerDialog(this, (v, y, m, day) -> {
            date.set(y, m, day);
            new TimePickerDialog(this, (t, h, min) -> {
                date.set(Calendar.HOUR_OF_DAY, h);
                date.set(Calendar.MINUTE, min);
                date.set(Calendar.SECOND, 0);
                date.set(Calendar.MILLISECOND, 0);
                if (date.getTimeInMillis() <= System.currentTimeMillis()) {
                    message("Choisissez une date et une heure futures.");
                    return;
                }
                reminder = date;
                if (Build.VERSION.SDK_INT >= 33 &&
                        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                                != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission
                            .POST_NOTIFICATIONS}, 12);
                } else schedule();
            }, date.get(Calendar.HOUR_OF_DAY), date.get(Calendar.MINUTE), true).show();
        }, date.get(Calendar.YEAR), date.get(Calendar.MONTH),
                date.get(Calendar.DAY_OF_MONTH));
        picker.getDatePicker().setMinDate(System.currentTimeMillis());
        picker.show();
    }

    @Override public void onRequestPermissionsResult(int requestCode,
                    String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(requestCode, permissions, grants);
        if (requestCode == 12 && grants.length > 0
                && grants[0] == PackageManager.PERMISSION_GRANTED) schedule();
        else if (requestCode == 12) message("Notifications non autorisées.");
    }

    private void schedule() {
        if (reminder == null) return;
        Intent intent = new Intent(this, ReminderReceiver.class);
        intent.putExtra("booking_id", id);
        PendingIntent pending = PendingIntent.getBroadcast(this, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarms = (AlarmManager) getSystemService(ALARM_SERVICE);
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,
                reminder.getTimeInMillis(), pending);
        message("Rappel programmé (heure approximative).");
    }
}
