package com.hotelbooking.activities.admin;

// Responsable : CHEIKH Mahmoud
import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import com.hotelbooking.R;
import com.hotelbooking.utils.ScreenActivity;
import org.json.JSONObject;
import java.util.Locale;

public class ResultatActivity extends ScreenActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!setup(R.layout.activity_resultat, "manager")) return;
        try {
            JSONObject result = new JSONObject(getIntent()
                    .getStringExtra("prediction_json"));
            int id = getIntent().getIntExtra("booking_id", -1);
            double percentage = result.optDouble("probability_percentage", Double.NaN);
            TextView probability = findViewById(R.id.resultProbability);
            TextView risk = findViewById(R.id.resultRisk);
            probability.setText(Double.isNaN(percentage) ? "Indisponible"
                    : String.format(Locale.FRANCE, "%.1f %%", percentage));
            risk.setText(result.optString("risk_label"));
            String level = result.optString("risk_level");
            int color = R.color.sb_text_secondary;
            if ("high".equals(level)) color = R.color.sb_risk_high;
            if ("medium".equals(level)) color = R.color.sb_risk_medium;
            if ("low".equals(level)) color = R.color.sb_risk_low;
            risk.setTextColor(getColor(color));
            probability.setTextColor(getColor(color));
            put(R.id.resultLabel, result.optString("prediction_label"));
            put(R.id.resultModel, "Modèle : " + result.optString("model_label"));
            put(R.id.resultRecommendation, result.optString("recommendation"));
            put(R.id.resultBooking, "Réservation #" + id);
            findViewById(R.id.resultBack).setOnClickListener(v -> finish());
            findViewById(R.id.resultDetails).setOnClickListener(v -> {
                Intent i = new Intent(this, DetailReservationActivity.class);
                i.putExtra("booking_id", id);
                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
                startActivity(i);
                finish();
            });
        } catch (Exception e) {
            message("Résultat indisponible.");
            finish();
        }
    }

    private void put(int id, String value) {
        ((TextView) findViewById(id)).setText(value);
    }
}
