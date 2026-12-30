/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : DetailReservationActivity.java
 * Responsable : MOUNTASSIR Ikram
 * Rôle        : écran 6 — détail d'une réservation : prédiction, statut (Django), rappels
 */
package com.emsi.smartbooking;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.emsi.smartbooking.data.ReservationRepository;
import com.emsi.smartbooking.ui.AnneauView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONObject;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Locale;

public class DetailReservationActivity extends EcranConnecte {

    private final ReservationRepository depot = new ReservationRepository();
    private Reservation r;
    private int id;
    private Spinner spStatut;
    private TextInputEditText etDate, etHeure;
    private TextInputLayout tilDate, tilHeure;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!session.estOuverte()) return;
        setContentView(R.layout.activity_detail_reservation);
        installerToolbar(getString(R.string.app_name), null, true);

        id = getIntent().getIntExtra(Reservation.EXTRA_ID, -1);   // getIntExtra("booking_id")
        spStatut = findViewById(R.id.spStatut);
        etDate = findViewById(R.id.etDateRappel);
        etHeure = findViewById(R.id.etHeureRappel);
        tilDate = findViewById(R.id.tilDateRappel);
        tilHeure = findViewById(R.id.tilHeureRappel);
        Ui.remplir(spStatut, Statut.TOUS);

        etDate.setOnClickListener(v -> choisirDate());
        etHeure.setOnClickListener(v -> choisirHeure());
        findViewById(R.id.btnRappel).setOnClickListener(v -> planifierRappel());
        findViewById(R.id.btnEnregistrerStatut).setOnClickListener(v ->
                changerStatut(Statut.TOUS[spStatut.getSelectedItemPosition()]));
        findViewById(R.id.btnConfirmer).setOnClickListener(v -> changerStatut(Statut.CONFIRMEE));
        findViewById(R.id.btnAnnulerResa).setOnClickListener(v -> changerStatut(Statut.ANNULEE));
        findViewById(R.id.btnPredire).setOnClickListener(v -> {
            Intent i = new Intent(this, PredictionActivity.class);
            i.putExtra(Reservation.EXTRA_ID, id);                 // putExtra("booking_id")
            startActivity(i);
        });
        findViewById(R.id.btnRetour).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Recharge depuis Django : une nouvelle prédiction ou un nouveau statut a pu être enregistré
        if (spStatut != null) chargerReservations(() -> {
            r = depot.trouver(id);
            if (r == null) {
                Toast.makeText(this, R.string.detail_introuvable, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            spStatut.setSelection(Arrays.asList(Statut.TOUS).indexOf(r.statut));
            afficher();
        });
    }

    private void afficher() {
        String niveau = r.niveau();
        ((TextView) findViewById(R.id.tvNumero)).setText("Réservation " + r.numero());
        ((TextView) findViewById(R.id.tvClientHotel)).setText(r.nomClient + " · " + r.hotelCourt());
        Ui.badge(findViewById(R.id.tvRisque), Risque.badge(niveau), Risque.couleur(niveau), Risque.fond(niveau));
        Ui.badgeStatut(findViewById(R.id.tvStatut), r.statut);
        findViewById(R.id.tvDemo).setVisibility(View.GONE);
        ((TextView) findViewById(R.id.tvArrivee)).setText(r.dateArrivee.substring(0, 5));
        ((TextView) findViewById(R.id.tvNuits)).setText(String.valueOf(r.nuits()));
        ((TextView) findViewById(R.id.tvAdultes)).setText(String.valueOf(r.adultes));
        ((TextView) findViewById(R.id.tvEnfants)).setText(String.valueOf(r.enfants));

        ((AnneauView) findViewById(R.id.anneau)).setValeur(Math.max(0, r.probabilite), Risque.couleur(niveau), false);
        Ui.badge(findViewById(R.id.tvRisqueGrand), Risque.badge(niveau), Risque.couleur(niveau), Risque.fond(niveau));
        ((TextView) findViewById(R.id.tvRecommandation)).setText(Risque.recommandation(niveau));
        ((TextView) findViewById(R.id.tvModele)).setText("Modèle : Gradient Boosting · réservée le "
                + Reservation.jjmmaaaa(r.dateCreation));

        TableLayout hotel = findViewById(R.id.tableHotel);
        hotel.removeAllViews();
        Ui.ligne(hotel, "Hôtel", r.hotelCourt());
        Ui.ligne(hotel, "Type", r.hotel == 0 ? "Hôtel urbain (City Hotel)" : "Hôtel de vacances (Resort Hotel)");
        Ui.ligne(hotel, "Ville", r.hotel == 0 ? "Lisbonne, Portugal" : "Faro, Portugal");
        Ui.ligne(hotel, "Chambre", r.chambre + " · " + r.typeChambre);

        TableLayout infos = findViewById(R.id.tableInfos);
        infos.removeAllViews();
        Ui.ligne(infos, "Date d'arrivée", r.dateArrivee);
        Ui.ligne(infos, "Réservée", r.delai + " jours avant");
        Ui.ligne(infos, "Nuits en semaine", String.valueOf(r.nuitsSemaine));
        Ui.ligne(infos, "Nuits de week-end", String.valueOf(r.nuitsWeekend));
        Ui.ligne(infos, "Voyageurs", r.voyageurs());
        Ui.ligne(infos, "Prix moyen / nuit", Math.round(r.prix) + " €");
        Ui.ligne(infos, "Prix total", Math.round(r.prixTotal) + " €");
        Ui.ligne(infos, "Dépôt", Reservation.DEPOTS[r.depot]);
        Ui.ligne(infos, "Parking", r.parking ? "Oui" : "Non");
        Ui.ligne(infos, "Demandes", r.demandes.isEmpty() ? "Aucune" : r.demandes);
        afficherRappels();
    }

    private void afficherRappels() {
        String[] rappels = session.rappels(r.id);
        TextView tv = findViewById(R.id.tvRappels);
        tv.setText(rappels.length == 0 ? getString(R.string.detail_rappels_aucun)
                : "Rappels : " + String.join(" · ", rappels));
    }

    /** PATCH reservations/{id}/status/ : Django vérifie que le changement est permis. */
    private void changerStatut(String statut) {
        try {
            JSONObject corps = new JSONObject();
            corps.put("status", Statut.code(statut));
            appeler("PATCH", "reservations/" + r.id + "/status/", corps, json -> {
                r.statut = statut;
                spStatut.setSelection(Arrays.asList(Statut.TOUS).indexOf(statut));
                Ui.badgeStatut(findViewById(R.id.tvStatut), statut);
                Toast.makeText(this, getString(R.string.statut_modifie, statut), Toast.LENGTH_SHORT).show();
            });
        } catch (Exception ignore) {
            // JSONObject.put ne peut pas échouer ici
        }
    }

    private void choisirDate() {
        Calendar c = Calendar.getInstance();
        DatePickerDialog d = new DatePickerDialog(this, (v, a, m, j) -> {
            etDate.setText(String.format(Locale.FRANCE, "%02d/%02d/%04d", j, m + 1, a));
            tilDate.setError(null);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        d.getDatePicker().setMinDate(c.getTimeInMillis() - 1000);
        d.show();
    }

    private void choisirHeure() {
        new TimePickerDialog(this, (v, h, m) -> {
            etHeure.setText(String.format(Locale.FRANCE, "%02d:%02d", h, m));
            tilHeure.setError(null);
        }, 10, 30, true).show();
    }

    private void planifierRappel() {
        String date = LoginActivity.texte(etDate);
        String heure = LoginActivity.texte(etHeure);
        tilDate.setError(date.isEmpty() ? getString(R.string.erreur_obligatoire) : null);
        tilHeure.setError(heure.isEmpty() ? getString(R.string.erreur_obligatoire) : null);
        if (date.isEmpty() || heure.isEmpty()) return;
        session.ajouterRappel(r.id, date + " à " + heure);
        Toast.makeText(this, getString(R.string.detail_rappel_ok, date, heure), Toast.LENGTH_LONG).show();
        etDate.setText("");
        etHeure.setText("");
        afficherRappels();
    }
}
