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

    @Override
    protected void onCreate(Bundle state) {

        super.onCreate(state);

        if (!setup(R.layout.activity_reservations, "manager")) {
            return;
        }

        hotelId = getIntent().getIntExtra("hotel_id", 0);

        risk = findViewById(R.id.resRisk);

        spinner(risk, Arrays.asList(
                "Tous",
                "Élevé",
                "Moyen",
                "Faible",
                "Non prédit",
                "Risque indisponible"
        ));

        // Configuration de la liste

        ListView listView = findViewById(R.id.resList);

        adapter = new ReservationAdapter(this, visible, true);

        listView.setAdapter(adapter);

        listView.setEmptyView(
                findViewById(R.id.resEmpty)
        );

        // Filtrage et actualisation

        findViewById(R.id.resFilter)
                .setOnClickListener(v -> filter());

        findViewById(R.id.resRefresh)
                .setOnClickListener(v -> {
                    if (!busy()) {
                        load();
                    }
                });

        findViewById(R.id.resBack)
                .setOnClickListener(v -> finish());

        // Clic simple : afficher le détail

        listView.setOnItemClickListener(
                (parent, view, position, id) ->
                        detail(visible.get(position))
        );

        // Appui long : afficher le menu contextuel

        listView.setOnItemLongClickListener(
                (parent, view, position, id) -> {

                    Reservation r = visible.get(position);

                    PopupMenu menu = new PopupMenu(this, view);

                    menu.inflate(R.menu.popup_reservation);

                    // Confirmation des réservations en attente

                    menu.getMenu()
                            .findItem(R.id.popupConfirm)
                            .setVisible(
                                    "pending".equals(r.getStatus())
                            );

                    // Annulation des réservations actives

                    menu.getMenu()
                            .findItem(R.id.popupCancel)
                            .setVisible(r.isActive());

                    // Suppression des réservations annulées

                    menu.getMenu()
                            .findItem(R.id.popupDelete)
                            .setVisible(
                                    "canceled".equals(r.getStatus())
                            );

                    // Gestion des actions du menu

                    menu.setOnMenuItemClickListener(item -> {

                        if (item.getItemId() == R.id.popupDetail) {

                            detail(r);

                        } else if (
                                item.getItemId() == R.id.popupConfirm
                        ) {

                            change(r, "confirmed");

                        } else if (
                                item.getItemId() == R.id.popupCancel
                        ) {

                            change(r, "canceled");

                        } else if (
                                item.getItemId() == R.id.popupDelete
                        ) {

                            supprimer(r);

                        } else {

                            return false;
                        }

                        return true;
                    });

                    menu.show();

                    return true;
                }
        );
    }

    // Actualisation lors du retour sur l'activité

    @Override
    protected void onResume() {

        super.onResume();

        if (alive() && !busy()) {

            load();
        }
    }

    // Chargement des réservations depuis Django

    private void load() {

        String query = hotelId == 0
                ? ""
                : "?hotel=" + hotelId;

        list("reservations/" + query, rows -> {

            all.clear();

            for (JSONObject row : rows) {

                Reservation reservation = new Reservation(row);

                reservation.setRisk("unavailable");

                all.add(reservation);
            }

            filter();

            // Chargement des prédictions associées

            list("predictions/", predictions -> {

                Map<Integer, JSONObject> latest =
                        PredictionIndex.latest(predictions);

                for (Reservation r : all) {

                    JSONObject p = latest.get(r.getId());

                    r.setRisk(
                            p == null
                                    ? "unknown"
                                    : p.optString(
                                            "risk_level",
                                            "unknown"
                                    )
                    );
                }

                filter();
            });
        });
    }

    // Filtrage selon le niveau de risque

    private void filter() {

        String[] values = {
                "all",
                "high",
                "medium",
                "low",
                "unknown",
                "unavailable"
        };

        int position = risk.getSelectedItemPosition();

        String selected = values[Math.max(0, position)];

        visible.clear();

        for (Reservation r : all) {

            if ("all".equals(selected)
                    || selected.equals(r.getRisk())) {

                visible.add(r);
            }
        }

        adapter.notifyDataSetChanged();
    }

    // Navigation vers le détail d'une réservation

    private void detail(Reservation r) {

        Intent intent = new Intent(
                this,
                DetailReservationActivity.class
        );

        intent.putExtra("booking_id", r.getId());

        startActivity(intent);
    }

    // Modification du statut d'une réservation

    private void change(Reservation r, String newStatus) {

        if (busy()) {
            return;
        }

        new AlertDialog.Builder(this)

                .setTitle("Modifier la réservation")

                .setMessage(
                        "Modifier la réservation #"
                                + r.getId()
                                + " ?"
                )

                .setNegativeButton("Retour", null)

                .setPositiveButton("Confirmer", (dialog, which) -> {

                    request(
                            "PATCH",
                            "reservations/" + r.getId() + "/status/",
                            object("status", newStatus),
                            response -> {

                                message("Statut actualisé.");

                                load();
                            }
                    );
                })

                .show();
    }

    // Suppression définitive d'une réservation annulée

    private void supprimer(Reservation reservation) {

        if (busy()) {
            return;
        }

        if (!"canceled".equals(reservation.getStatus())) {

            message(
                    "Seules les réservations annulées "
                            + "peuvent être supprimées."
            );

            return;
        }

        new AlertDialog.Builder(this)

                .setTitle("Supprimer une réservation")

                .setMessage(
                        "Voulez-vous supprimer définitivement "
                                + "la réservation #"
                                + reservation.getId()
                                + " ?"
                )

                .setNegativeButton("Retour", null)

                .setPositiveButton("Supprimer", (dialog, which) -> {

                    request(
                            "DELETE",
                            "reservations/" + reservation.getId() + "/",
                            null,
                            response -> {

                                message(
                                        "Réservation supprimée "
                                                + "avec succès."
                                );

                                load();
                            }
                    );
                })

                .show();
    }
}