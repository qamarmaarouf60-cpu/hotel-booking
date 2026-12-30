/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : DashboardActivity.java
 * Responsable : CHEIKH Mahmoud
 * Rôle        : Écran 2 - tableau de bord : KPI, graphiques, alertes, prochaines arrivées, actions rapides
 */
package com.emsi.smartbooking;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.emsi.smartbooking.data.Admin;
import com.emsi.smartbooking.data.ReservationRepository;
import com.emsi.smartbooking.ui.GraphiqueView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Locale;

public class DashboardActivity extends EcranConnecte {

    public static final String EXTRA_HOTEL = "hotel";            // 0 = tous, 1 = City, 2 = Resort
    public static final String[] HOTELS = {"Tous les hôtels", "City Hotel (Lisbonne)", "Resort Hotel (Faro)"};
    private static final int ANNEE_GRAPHIQUES = 1;                // 2016 : la seule année complète du dataset

    private Spinner spHotel;
    private ReservationRepository depot;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!session.estOuverte()) return;
        setContentView(R.layout.activity_dashboard);
        installerToolbar(getString(R.string.app_name), null, false);
        depot = new ReservationRepository(this);

        // Nom reçu de la connexion (getStringExtra), sinon celui de la session
        String nom = getIntent().getStringExtra(LoginActivity.EXTRA_USERNAME);
        if (nom == null) nom = session.admin().nomComplet;
        int heure = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        ((TextView) findViewById(R.id.tvSalut)).setText(heure >= 5 && heure < 18 ? "Bonjour," : "Bonsoir,");
        ((TextView) findViewById(R.id.tvNom)).setText(nom);

        spHotel = findViewById(R.id.spHotel);
        Ui.remplir(spHotel, HOTELS);
        if (savedInstanceState == null) spHotel.setSelection(session.admin().hotel);
        spHotel.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                charger();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        action(R.id.actionPrediction, R.drawable.ic_add_chart, R.string.action_prediction, R.string.action_prediction_desc,
                v -> startActivity(new Intent(this, PredictionActivity.class)));
        action(R.id.actionReservations, R.drawable.ic_list_alt, R.string.action_reservations, R.string.action_reservations_desc,
                v -> ouvrirReservations(null, null));
        action(R.id.actionStatistiques, R.drawable.ic_query_stats, R.string.action_statistiques, R.string.action_statistiques_desc,
                v -> ouvrirStatistiques());
        findViewById(R.id.btnToutesAlertes).setOnClickListener(v -> ouvrirReservations(Risque.ELEVE, null));
        findViewById(R.id.btnToutesResa).setOnClickListener(v -> ouvrirReservations(null, null));
        // Carte « Réservations à risque » : ouvre la liste filtrée sur le risque élevé
        findViewById(R.id.kpiRisque).setOnClickListener(v -> ouvrirReservations(Risque.ELEVE, null));
        findViewById(R.id.kpiRisque).setForeground(getDrawable(R.drawable.effet_clic));
        findViewById(R.id.carteAttente).setOnClickListener(v -> ouvrirReservations(null, Statut.EN_ATTENTE));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (spHotel != null) chargerReservations(this::charger);   // GET reservations/ (Django)     // les données ont pu changer (nouvelle réservation, statut...)
    }

    private int hotel() {
        return spHotel.getSelectedItemPosition();
    }

    /** Met à jour tout le tableau de bord selon l'hôtel choisi. */
    private void charger() {
        ArrayList<Reservation> liste = depot.parHotel(hotel());
        int total = liste.size();
        int annulees = ReservationRepository.compter(liste, Statut.ANNULEE);
        int confirmees = ReservationRepository.compter(liste, Statut.CONFIRMEE);
        int attente = ReservationRepository.compter(liste, Statut.EN_ATTENTE);
        int eleve = ReservationRepository.compterNiveau(liste, Risque.ELEVE);
        double taux = total == 0 ? 0 : 100.0 * annulees / total;

        // Taux réel du dataset sur 2016, pour comparer
        int resa2016 = 0, annul2016 = 0;
        float[] parMois = new float[12], tauxMois = new float[12];
        for (int m = 0; m < 12; m++) {
            int[] v = DonneesFictives.mois(hotel(), ANNEE_GRAPHIQUES, m);
            parMois[m] = v[0];
            tauxMois[m] = v[0] == 0 ? 0 : 100f * v[1] / v[0];
            resa2016 += v[0];
            annul2016 += v[1];
        }

        Ui.kpi(findViewById(R.id.kpiTotal), R.drawable.ic_calendar_month, R.color.navy, R.color.or_teinte,
                String.valueOf(total), getString(R.string.kpi_total), "Dans l'application");
        Ui.kpi(findViewById(R.id.kpiTaux), R.drawable.ic_trending_down, R.color.info, R.color.info_fond,
                Ui.pourcent(taux), getString(R.string.kpi_taux),
                "Dataset 2016 : " + Ui.pourcent(resa2016 == 0 ? 0 : 100.0 * annul2016 / resa2016));
        Ui.kpi(findViewById(R.id.kpiRisque), R.drawable.ic_warning, R.color.danger, R.color.danger_fond,
                String.valueOf(eleve), getString(R.string.kpi_risque),
                "Probabilité ≥ " + Math.round(Risque.SEUIL_ELEVE * 100) + " %");
        Ui.kpi(findViewById(R.id.kpiConfirmees), R.drawable.ic_check_circle, R.color.succes, R.color.succes_fond,
                String.valueOf(confirmees), getString(R.string.kpi_confirmees),
                total == 0 ? "" : Ui.pourcent(100.0 * confirmees / total) + " du total");
        ((TextView) findViewById(R.id.tvAttente)).setText(String.format(Locale.FRANCE,
                "%d réservation(s) en attente de confirmation", attente));

        // Graphiques (vraies données du dataset)
        ((TextView) findViewById(R.id.tvGraphResaTitre)).setText(R.string.graph_reservations_titre);
        ((TextView) findViewById(R.id.tvGraphResaSous)).setText(getString(R.string.graph_reservations_sous_titre,
                DonneesFictives.ANNEES[ANNEE_GRAPHIQUES]));
        ((GraphiqueView) findViewById(R.id.graphReservations)).setDonnees(parMois, Ui.MOIS_COURTS, false, "");
        ((TextView) findViewById(R.id.tvGraphAnnulTitre)).setText(R.string.graph_annulations_titre);
        ((TextView) findViewById(R.id.tvGraphAnnulSous)).setText(getString(R.string.graph_annulations_sous_titre,
                HOTELS[hotel()] + " · " + DonneesFictives.ANNEES[ANNEE_GRAPHIQUES]));
        ((GraphiqueView) findViewById(R.id.graphAnnulations)).setDonnees(tauxMois, Ui.MOIS_COURTS, true, " %");

        // Alertes : risque élevé ou moyen, pas encore annulées / terminées, du plus risqué au moins risqué
        ArrayList<Reservation> alertes = new ArrayList<>();
        for (Reservation r : liste) {
            boolean active = Statut.EN_ATTENTE.equals(r.statut) || Statut.CONFIRMEE.equals(r.statut);
            if (active && !Risque.FAIBLE.equals(r.niveau())) alertes.add(r);
        }
        Collections.sort(alertes, (a, b) -> Double.compare(b.probabilite, a.probabilite));
        afficher(findViewById(R.id.listeAlertes), alertes, 3);
        findViewById(R.id.tvAlertesVide).setVisibility(alertes.isEmpty() ? View.VISIBLE : View.GONE);

        // Prochaines arrivées (déjà triées par date), hors annulées
        ArrayList<Reservation> prochaines = new ArrayList<>();
        String aujourdhui = ReservationRepository.iso(Calendar.getInstance());
        for (Reservation r : liste) {
            if (!Statut.ANNULEE.equals(r.statut) && r.dateIso.compareTo(aujourdhui) >= 0) {
                prochaines.add(r);
            }
        }
        afficher(findViewById(R.id.listeRecentes), prochaines, 4);
    }

    private void afficher(LinearLayout conteneur, ArrayList<Reservation> liste, int max) {
        conteneur.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < Math.min(max, liste.size()); i++) {
            Reservation r = liste.get(i);
            View v = inflater.inflate(R.layout.item_reservation, conteneur, false);
            ReservationAdapter.lier(v, r);
            v.setBackgroundResource(android.R.color.transparent);
            v.setClickable(true);
            v.setFocusable(true);
            v.setForeground(getDrawable(R.drawable.effet_clic));
            v.setOnClickListener(x -> ouvrirDetail(r.id));
            conteneur.addView(v);
        }
    }

    private void action(int id, int icone, int titre, int description, View.OnClickListener clic) {
        View carte = findViewById(id);
        ((ImageView) carte.findViewById(R.id.actionIcone)).setImageResource(icone);
        ((TextView) carte.findViewById(R.id.actionTitre)).setText(titre);
        ((TextView) carte.findViewById(R.id.actionDescription)).setText(description);
        carte.setOnClickListener(clic);
    }

    private void ouvrirDetail(int id) {
        Intent i = new Intent(this, DetailReservationActivity.class);
        i.putExtra(Reservation.EXTRA_ID, id);
        startActivity(i);
    }

    private void ouvrirReservations(String risque, String statut) {
        Intent i = new Intent(this, ReservationsActivity.class);
        i.putExtra(EXTRA_HOTEL, hotel());
        i.putExtra(ReservationsActivity.EXTRA_RISQUE, risque);
        i.putExtra(ReservationsActivity.EXTRA_STATUT, statut);
        startActivity(i);
    }

    private void ouvrirStatistiques() {
        Intent i = new Intent(this, StatistiquesActivity.class);
        i.putExtra(EXTRA_HOTEL, hotel());
        startActivity(i);
    }

    // ---------- menu : notifications, profil ----------

    @Override
    protected int hotelChoisi() {
        return hotel();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.menu_notifications) {
            notifications();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void notifications() {
        ArrayList<Reservation> liste = depot.toutes();
        int eleve = 0;
        for (Reservation r : liste) {
            if (Risque.ELEVE.equals(r.niveau()) && Statut.EN_ATTENTE.equals(r.statut)) eleve++;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("• ").append(eleve).append(" réservation(s) en attente avec un risque élevé\n");
        sb.append("• ").append(ReservationRepository.compter(liste, Statut.EN_ATTENTE)).append(" réservation(s) à confirmer\n\n");
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.notifications_titre)
                .setMessage(sb.toString().trim())
                .setPositiveButton(R.string.fermer, null)
                .setNeutralButton(R.string.action_reservations, (d, w) -> ouvrirReservations(Risque.ELEVE, Statut.EN_ATTENTE))
                .show();
    }
}
