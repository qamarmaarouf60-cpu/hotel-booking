/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : ResultatActivity.java
 * Responsable : MAAROUF Qamar
 * Rôle        : écran 4 — résultat de la prédiction renvoyée par Django (déjà enregistrée)
 */
package com.emsi.smartbooking;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TableLayout;
import android.widget.TextView;

import com.emsi.smartbooking.ui.AnneauView;

public class ResultatActivity extends EcranConnecte {

    // Clés des extras envoyés par la Prédiction
    public static final String EXTRA_PROBA = "probabilite";
    public static final String EXTRA_CLIENT = "client";
    public static final String EXTRA_HOTEL = "hotel_date";
    public static final String EXTRA_RESUME = "resume";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!session.estOuverte()) return;
        setContentView(R.layout.activity_resultat);
        installerToolbar(getString(R.string.resultat_titre), getString(R.string.app_name), true);

        // Relit les extras (getIntExtra, getDoubleExtra, getStringExtra, getStringArrayExtra)
        int id = getIntent().getIntExtra(Reservation.EXTRA_ID, -1);
        double probabilite = getIntent().getDoubleExtra(EXTRA_PROBA, 0);
        String niveau = Risque.niveau(probabilite);

        ((TextView) findViewById(R.id.tvClient)).setText(getIntent().getStringExtra(EXTRA_CLIENT));
        ((TextView) findViewById(R.id.tvHotelDate)).setText(getIntent().getStringExtra(EXTRA_HOTEL));
        ((AnneauView) findViewById(R.id.anneau)).setValeur(probabilite, Risque.couleur(niveau), savedInstanceState == null);
        Ui.badge(findViewById(R.id.tvRisque), Risque.badge(niveau), Risque.couleur(niveau), Risque.fond(niveau));
        ((TextView) findViewById(R.id.tvRecommandation)).setText(Risque.recommandation(niveau));

        // Ce qui compte le plus pour le modèle (importance par permutation, notebook 15)
        ((TextView) findViewById(R.id.tvRaisonsHausse)).setText(
                "• Délai entre la réservation et l'arrivée\n• Pays du client (Portugal)\n"
                        + "• Agence de voyage (n° 9 et n° 240)\n• Place de parking\n• Demandes spéciales");
        ((TextView) findViewById(R.id.tvRaisonsBaisse)).setText(
                "Gradient Boosting · F1 70,18 % · AUC 90,06 % · rappel 85,27 %");

        TableLayout table = findViewById(R.id.tableResume);
        String[] resume = getIntent().getStringArrayExtra(EXTRA_RESUME);
        if (resume != null) {
            for (int i = 0; i + 1 < resume.length; i += 2) Ui.ligne(table, resume[i], resume[i + 1]);
        }

        // Voir la réservation : la prédiction y est déjà enregistrée par Django
        findViewById(R.id.btnEnregistrer).setOnClickListener(v -> {
            Intent i = new Intent(this, DetailReservationActivity.class);
            i.putExtra(Reservation.EXTRA_ID, id);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            finish();
        });
        findViewById(R.id.btnModifier).setOnClickListener(v -> finish());   // retour au formulaire rempli
        findViewById(R.id.btnNouvelle).setOnClickListener(v -> finish());
    }
}
