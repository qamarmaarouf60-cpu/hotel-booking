/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : StatistiquesActivity.java
 * Responsable : MAAROUF Qamar
 * Rôle        : Écran 7 - statistiques par hôtel et par année : KPI, graphiques,
 *               comparaison des hôtels et tableau mensuel (TableLayout) avec la météo
 */
package com.emsi.smartbooking;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Spinner;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.emsi.smartbooking.ui.GraphiqueView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.Locale;

public class StatistiquesActivity extends EcranConnecte {

    private Spinner spHotel, spAnnee;
    private TableLayout tableMois;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!session.estOuverte()) return;
        setContentView(R.layout.activity_statistiques);
        installerToolbar(getString(R.string.stats_titre), getString(R.string.app_name), true);

        spHotel = findViewById(R.id.spHotelStats);
        spAnnee = findViewById(R.id.spAnnee);
        tableMois = findViewById(R.id.tableMois);
        Ui.remplir(spHotel, DashboardActivity.HOTELS);
        Ui.remplir(spAnnee, DonneesFictives.ANNEES);

        if (savedInstanceState == null) {
            spHotel.setSelection(getIntent().getIntExtra(DashboardActivity.EXTRA_HOTEL, 0));
            spAnnee.setSelection(1);   // 2016 : la seule année complète
        }

        AdapterView.OnItemSelectedListener ecouteur = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                afficher();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        spHotel.setOnItemSelectedListener(ecouteur);
        spAnnee.setOnItemSelectedListener(ecouteur);
    }

    private void afficher() {
        int hotel = spHotel.getSelectedItemPosition();
        int annee = spAnnee.getSelectedItemPosition();

        float[] resa = new float[12], taux = new float[12];
        int total = 0, annulations = 0, moisAvecDonnees = 0;
        tableMois.removeViews(1, tableMois.getChildCount() - 1);   // garde l'en-tête
        for (int m = 0; m < 12; m++) {
            int[] v = DonneesFictives.mois(hotel, annee, m);
            resa[m] = v[0];
            taux[m] = v[0] == 0 ? 0 : 100f * v[1] / v[0];
            total += v[0];
            annulations += v[1];
            if (v[0] > 0) moisAvecDonnees++;
            ligneTableau(m, v);
        }

        boolean vide = total == 0;
        findViewById(R.id.tvAucuneDonnee).setVisibility(vide ? View.VISIBLE : View.GONE);
        Ui.kpi(findViewById(R.id.kpiTotal), R.drawable.ic_calendar_month, R.color.navy, R.color.or_teinte,
                String.format(Locale.FRANCE, "%,d", total), getString(R.string.stats_total), DonneesFictives.ANNEES[annee]);
        Ui.kpi(findViewById(R.id.kpiAnnulations), R.drawable.ic_cancel, R.color.danger, R.color.danger_fond,
                String.format(Locale.FRANCE, "%,d", annulations), getString(R.string.stats_annulations), "");
        Ui.kpi(findViewById(R.id.kpiTaux), R.drawable.ic_trending_down, R.color.info, R.color.info_fond,
                Ui.pourcent(vide ? 0 : 100.0 * annulations / total), getString(R.string.stats_taux), "");
        Ui.kpi(findViewById(R.id.kpiMoyenne), R.drawable.ic_bar_chart, R.color.succes, R.color.succes_fond,
                String.format(Locale.FRANCE, "%,d", moisAvecDonnees == 0 ? 0 : total / moisAvecDonnees),
                getString(R.string.stats_moyenne), moisAvecDonnees + " mois avec données");

        ((TextView) findViewById(R.id.tvGraphResa)).setText(R.string.stats_graph_resa);
        ((GraphiqueView) findViewById(R.id.graphReservations)).setDonnees(resa, Ui.MOIS_COURTS, true, "");
        ((TextView) findViewById(R.id.tvGraphTaux)).setText(R.string.stats_graph_taux);
        ((GraphiqueView) findViewById(R.id.graphTaux)).setDonnees(taux, Ui.MOIS_COURTS, false, " %");

        // Comparaison City / Resort sur l'année choisie
        ((TextView) findViewById(R.id.tvComparaisonAide)).setText(getString(R.string.stats_comparaison_aide)
                + " (" + DonneesFictives.ANNEES[annee] + ")");
        comparer(1, annee, R.id.barreCity, R.id.tvTauxCity, R.color.navy);
        comparer(2, annee, R.id.barreResort, R.id.tvTauxResort, R.color.or);
    }

    private void comparer(int hotel, int annee, int barreId, int texteId, int couleur) {
        int t = 0, a = 0;
        for (int m = 0; m < 12; m++) {
            int[] v = DonneesFictives.mois(hotel, annee, m);
            t += v[0];
            a += v[1];
        }
        double taux = t == 0 ? 0 : 100.0 * a / t;
        LinearProgressIndicator barre = findViewById(barreId);
        barre.setIndicatorColor(ContextCompat.getColor(this, couleur));
        barre.setProgress((int) Math.round(taux));
        ((TextView) findViewById(texteId)).setText(Ui.pourcent(taux));
    }

    /** Une ligne (TableRow) par mois. */
    private void ligneTableau(int m, int[] v) {
        TableRow ligne = new TableRow(this);
        if (m % 2 == 1) ligne.setBackgroundColor(ContextCompat.getColor(this, R.color.ivoire));
        ligne.addView(cellule(Ui.MOIS_ABREGES[m], Gravity.START, R.color.texte));
        if (v[0] == 0) {
            for (int i = 0; i < 5; i++) ligne.addView(cellule("—", Gravity.CENTER, R.color.texte_discret));
        } else {
            double taux = 100.0 * v[1] / v[0];
            ligne.addView(cellule(String.format(Locale.FRANCE, "%,d", v[0]), Gravity.END, R.color.texte));
            ligne.addView(cellule(String.format(Locale.FRANCE, "%,d", v[1]), Gravity.END, R.color.texte));
            ligne.addView(cellule(String.format(Locale.FRANCE, "%.1f %%", taux), Gravity.END,
                    taux >= 40 ? R.color.danger : taux >= 30 ? R.color.alerte : R.color.succes));
            ligne.addView(cellule(String.format(Locale.FRANCE, "%.1f °C", v[2] / 10.0), Gravity.END, R.color.texte));
            ligne.addView(cellule(v[3] + " %", Gravity.END, R.color.texte));
        }
        tableMois.addView(ligne);
    }

    private TextView cellule(String texte, int gravite, int couleur) {
        TextView tv = new TextView(this);
        tv.setText(texte);
        tv.setGravity(gravite);
        tv.setTextSize(13);
        tv.setTextColor(ContextCompat.getColor(this, couleur));
        int p = (int) (10 * getResources().getDisplayMetrics().density);
        tv.setPadding(p, p, p, p);
        return tv;
    }
}
