/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : ClientActivity.java
 * Responsable : MOUNTASSIR Ikram
 * Rôle        : espace client — mes réservations (ListView), annulation, accès à une nouvelle réservation
 */
package com.emsi.smartbooking;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.emsi.smartbooking.data.ReservationRepository;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Locale;

public class ClientActivity extends EcranConnecte {

    private final ReservationRepository depot = new ReservationRepository();
    private final ArrayList<Reservation> liste = new ArrayList<>();
    private ReservationAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!session.estOuverte()) return;
        setContentView(R.layout.activity_client);
        installerToolbar(getString(R.string.app_name), getString(R.string.client_sous_titre), false);

        // Nom reçu de la connexion : getStringExtra("username")
        String nom = getIntent().getStringExtra(LoginActivity.EXTRA_USERNAME);
        ((TextView) findViewById(R.id.tvNom)).setText(nom == null ? session.admin().nomComplet : nom);

        ListView lv = findViewById(R.id.listeReservations);
        adapter = new ReservationAdapter(this, liste, true);   // true = sans le risque (réservé au gestionnaire)
        lv.setAdapter(adapter);
        lv.setOnItemClickListener((parent, view, position, id) -> details(liste.get(position)));

        findViewById(R.id.btnReserver).setOnClickListener(v ->
                startActivity(new Intent(this, ReserverActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // GET reservations/ : pour un client, Django renvoie seulement ses réservations
        if (adapter != null) chargerReservations(() -> {
            liste.clear();
            liste.addAll(depot.toutes());
            adapter.notifyDataSetChanged();
            findViewById(R.id.tvVide).setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
            ((TextView) findViewById(R.id.tvNombre)).setText(String.format(Locale.FRANCE,
                    "%d réservation(s)", liste.size()));
        });
    }

    /** Boîte de dialogue : détail de la réservation et bouton d'annulation. */
    private void details(Reservation r) {
        boolean annulable = Statut.EN_ATTENTE.equals(r.statut) || Statut.CONFIRMEE.equals(r.statut);
        String texte = r.hotelCourt() + " · chambre " + r.chambre + " (" + r.typeChambre + ")"
                + "\nArrivée le " + r.dateArrivee + " · " + r.nuits() + " nuit(s)"
                + "\n" + r.voyageurs()
                + "\nPrix total : " + Math.round(r.prixTotal) + " €"
                + "\nDépôt : " + Reservation.DEPOTS[r.depot]
                + "\nStatut : " + r.statut;
        MaterialAlertDialogBuilder d = new MaterialAlertDialogBuilder(this)
                .setTitle("Réservation " + r.numero())
                .setMessage(texte)
                .setPositiveButton(R.string.fermer, null);
        if (annulable) d.setNegativeButton(R.string.client_annuler, (x, w) -> confirmerAnnulation(r));
        d.show();
    }

    private void confirmerAnnulation(Reservation r) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.client_annuler)
                .setMessage("Annuler la réservation " + r.numero() + " du " + r.dateArrivee + " ?")
                .setNegativeButton(R.string.retour, null)
                .setPositiveButton(R.string.client_annuler, (x, w) ->
                        // POST reservations/{id}/cancel/ : Django passe le statut à « canceled »
                        appeler("POST", "reservations/" + r.id + "/cancel/", null, json -> {
                            Toast.makeText(this, "Réservation " + r.numero() + " annulée.", Toast.LENGTH_SHORT).show();
                            onResume();
                        }))
                .show();
    }
}
