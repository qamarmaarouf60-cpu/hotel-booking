package com.hotelbooking.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.hotelbooking.R;
import com.hotelbooking.models.Reservation;

import java.util.List;

public class ReservationAdapter extends ArrayAdapter<Reservation> {

    private final boolean manager;

    public ReservationAdapter(
            Context context,
            List<Reservation> rows,
            boolean manager
    ) {

        super(context, R.layout.item_reservation, rows);

        this.manager = manager;
    }

    @Override
    public View getView(
            int position,
            View view,
            ViewGroup parent
    ) {

        // Chargement du layout d'une reservation

        if (view == null) {

            view = LayoutInflater.from(getContext())

                    .inflate(
                            R.layout.item_reservation,
                            parent,
                            false
                    );
        }

        // Recuperation de la reservation

        Reservation item = getItem(position);

        TextView title = view.findViewById(R.id.rowTitle);

        TextView detail = view.findViewById(R.id.rowDetail);

        TextView badge = view.findViewById(R.id.rowRisk);

        // Affichage des informations

        title.setText(
                "#" + item.getId()
                + " - " + item.getHotel()
        );

        detail.setText(
                "Chambre " + item.getRoom()
                + " • " + item.getArrival()
                + " → " + item.getDeparture()
                + "\n" + label(item.getStatus())
                + " • Total : " + item.getPrice()
        );

        // Le risque est visible uniquement par le manager

        badge.setVisibility(
                manager ? View.VISIBLE : View.GONE
        );

        String risk = item.getRisk();

        int color = R.color.sb_text_secondary;

        String text = "Non prédit";

        if ("unavailable".equals(risk)) {

            text = "Indisponible";
        }

        if ("high".equals(risk)) {

            text = "Élevé";

            color = R.color.sb_risk_high;
        }

        if ("medium".equals(risk)) {

            text = "Moyen";

            color = R.color.sb_risk_medium;
        }

        if ("low".equals(risk)) {

            text = "Faible";

            color = R.color.sb_risk_low;
        }

        badge.setText(text);

        badge.setTextColor(
                ContextCompat.getColor(
                        getContext(),
                        color
                )
        );

        return view;
    }

    // Traduction du statut

    private String label(String value) {

        switch (value) {

            case "pending":
                return "En attente";

            case "confirmed":
                return "Confirmée";

            case "canceled":
                return "Annulée";

            case "completed":
                return "Terminée";

            default:
                return value;
        }
    }
}