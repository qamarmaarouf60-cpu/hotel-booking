/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : ReservationAdapter.java
 * Responsable : MOUNTASSIR Ikram
 * Rôle        : ArrayAdapter de la ListView des réservations (une carte par réservation)
 */
package com.emsi.smartbooking;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.ArrayList;

public class ReservationAdapter extends ArrayAdapter<Reservation> {

    private boolean client = false;

    public ReservationAdapter(Context context, ArrayList<Reservation> reservations) {
        super(context, R.layout.item_reservation, reservations);
    }

    /** client = true : on cache la probabilité et le risque (réservés au gestionnaire). */
    public ReservationAdapter(Context context, ArrayList<Reservation> reservations, boolean client) {
        this(context, reservations);
        this.client = client;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        View v = convertView;
        if (v == null) v = LayoutInflater.from(getContext()).inflate(R.layout.item_reservation, parent, false);
        lier(v, getItem(position));
        if (client) {
            v.findViewById(R.id.barreRisque).setVisibility(View.GONE);
            v.findViewById(R.id.tvProba).setVisibility(View.GONE);
            v.findViewById(R.id.tvRisque).setVisibility(View.GONE);
            v.findViewById(R.id.liseret).setBackgroundColor(ContextCompat.getColor(getContext(), Statut.couleur(getItem(position).statut)));
        }
        return v;
    }

    /** Remplit une carte item_reservation (utilisé aussi par le tableau de bord). */
    public static void lier(View v, Reservation r) {
        Context c = v.getContext();
        String niveau = r.niveau();
        int couleur = ContextCompat.getColor(c, Risque.couleur(niveau));

        ((TextView) v.findViewById(R.id.tvNumero)).setText(r.numero());
        v.findViewById(R.id.tvDemo).setVisibility(View.GONE);
        Ui.badgeStatut(v.findViewById(R.id.tvStatut), r.statut);
        String client = r.nomClient == null || r.nomClient.isEmpty() ? "Client non renseigné" : r.nomClient;
        ((TextView) v.findViewById(R.id.tvClient)).setText(client + " · " + r.hotelCourt());
        ((TextView) v.findViewById(R.id.tvInfos)).setText("Arrivée " + r.dateArrivee + " · " + r.nuits()
                + (r.nuits() > 1 ? " nuits · " : " nuit · ") + r.voyageurs());
        v.findViewById(R.id.liseret).setBackgroundColor(couleur);
        LinearProgressIndicator barre = v.findViewById(R.id.barreRisque);
        barre.setIndicatorColor(couleur);
        barre.setProgress(r.pourcentage());
        ((TextView) v.findViewById(R.id.tvProba)).setText(r.pourcentage() + " %");
        Ui.badgeRisque(v.findViewById(R.id.tvRisque), niveau);
        v.setContentDescription("Réservation " + r.numero() + ", " + client + ", risque " + niveau
                + " " + r.pourcentage() + " pour cent, " + r.statut);
    }

    static ColorStateList teinte(Context c, int couleurRes) {
        return ColorStateList.valueOf(ContextCompat.getColor(c, couleurRes));
    }
}
