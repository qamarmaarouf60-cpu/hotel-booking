/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : ReservationsActivity.java
 * Responsable : MOUNTASSIR Ikram
 * Rôle        : Écran 5 - liste des réservations : recherche, filtres (risque, hôtel, statut, date),
 *               clic = détail, appui long = PopupMenu (détails, confirmer, annuler, supprimer)
 */
package com.emsi.smartbooking;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.util.Log;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.emsi.smartbooking.data.ReservationRepository;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class ReservationsActivity extends EcranConnecte {

    public static final String EXTRA_RISQUE = "risque";
    public static final String EXTRA_STATUT = "statut";

    private static final String[] PERIODES = {"Toutes les dates", "Aujourd'hui", "Cette semaine", "Ce mois-ci", "Date précise…"};
    private static final String[] RISQUES = {"Tous les niveaux de risque", "Risque faible", "Risque moyen", "Risque élevé"};
    private static final String[] STATUTS = {"Tous les statuts", Statut.EN_ATTENTE, Statut.CONFIRMEE, Statut.ANNULEE, Statut.TERMINEE};

    private final ArrayList<Reservation> liste = new ArrayList<>();
    private ReservationAdapter adapter;
    private ReservationRepository depot;
    private EditText etRecherche;
    private Spinner spRisque;
    private TextView tvResume;

    // Filtres (gardés lors de la rotation)
    private int hotel, statut, periode;
    private String dateIso = "", dateAffichee = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!session.estOuverte()) return;
        setContentView(R.layout.activity_reservations);
        installerToolbar(getString(R.string.reservations_titre), getString(R.string.reservations_sous_titre), true);
        depot = new ReservationRepository(this);

        etRecherche = findViewById(R.id.etRecherche);
        spRisque = findViewById(R.id.spRisque);
        Ui.remplir(spRisque, RISQUES);
        tvResume = findViewById(R.id.tvResume);
        ListView lv = findViewById(R.id.listeReservations);

        // ListView + ArrayAdapter + ArrayList
        adapter = new ReservationAdapter(this, liste);
        lv.addFooterView(LayoutInflater.from(this).inflate(R.layout.pied_liste, lv, false), null, false);
        lv.setAdapter(adapter);

        if (savedInstanceState != null) {
            hotel = savedInstanceState.getInt("hotel");
            statut = savedInstanceState.getInt("statut");
            periode = savedInstanceState.getInt("periode");
            dateIso = savedInstanceState.getString("dateIso", "");
            dateAffichee = savedInstanceState.getString("dateAffichee", "");
        } else {
            // Filtres reçus du tableau de bord (getIntExtra / getStringExtra)
            hotel = getIntent().getIntExtra(DashboardActivity.EXTRA_HOTEL, 0);
            String risque = getIntent().getStringExtra(EXTRA_RISQUE);
            if (Risque.FAIBLE.equals(risque)) spRisque.setSelection(1);
            else if (Risque.MOYEN.equals(risque)) spRisque.setSelection(2);
            else if (Risque.ELEVE.equals(risque)) spRisque.setSelection(3);
            String s = getIntent().getStringExtra(EXTRA_STATUT);
            for (int i = 1; i < STATUTS.length; i++) if (STATUTS[i].equals(s)) statut = i;
        }

        spRisque.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                charger();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        etRecherche.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                charger();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        findViewById(R.id.btnFiltres).setOnClickListener(v -> ouvrirFiltres());
        findViewById(R.id.btnEffacer).setOnClickListener(v -> effacerFiltres());
        findViewById(R.id.btnEffacerVide).setOnClickListener(v -> effacerFiltres());

        lv.setOnItemClickListener((parent, view, position, id) -> ouvrirDetail(liste.get(position).id));
        lv.setOnItemLongClickListener((parent, view, position, id) -> {
            menuContextuel(view, liste.get(position));
            return true;
        });

        int nouvelle = getIntent().getIntExtra(Reservation.EXTRA_ID, -1);   // getIntExtra("booking_id")
        if (savedInstanceState == null && nouvelle != -1) {
            lv.post(() -> {
                for (int i = 0; i < liste.size(); i++) if (liste.get(i).id == nouvelle) lv.setSelection(i);
            });
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("hotel", hotel);
        out.putInt("statut", statut);
        out.putInt("periode", periode);
        out.putString("dateIso", dateIso);
        out.putString("dateAffichee", dateAffichee);
    }

    // ---------- Cycle de vie (messages visibles dans Logcat, filtre « Reservations ») ----------

    private static final String TAG = "Reservations";

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart : l'écran devient visible");
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume : liste actualisée");
        if (adapter != null) chargerReservations(this::charger);   // GET reservations/ (Django)    // un statut a pu changer dans le détail -> notifyDataSetChanged()
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, "onPause : l'écran passe au second plan");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop : l'écran n'est plus visible");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "onDestroy : activité détruite (retour ou rotation de l'écran)");
    }

    private String risqueChoisi() {
        int p = spRisque.getSelectedItemPosition();
        return p <= 0 ? null : Risque.NIVEAUX[p - 1];   // Faible, Moyen, Élevé
    }

    /** Recharge la liste avec la recherche et les filtres, puis notifyDataSetChanged(). */
    private void charger() {
        liste.clear();
        liste.addAll(depot.filtrer(etRecherche.getText().toString(), hotel, risqueChoisi(),
                statut == 0 ? null : STATUTS[statut], periode, dateIso));
        adapter.notifyDataSetChanged();

        ArrayList<String> actifs = new ArrayList<>();
        if (hotel != 0) actifs.add(DashboardActivity.HOTELS[hotel]);
        if (statut != 0) actifs.add(STATUTS[statut]);
        if (periode != 0) actifs.add(periode == ReservationRepository.DATE_PRECISE ? dateAffichee : PERIODES[periode]);
        String resume = getString(R.string.reservations_nombre, liste.size());
        if (!actifs.isEmpty()) resume += " · " + String.join(", ", actifs);
        tvResume.setText(resume);
        if (getSupportActionBar() != null) getSupportActionBar().setSubtitle(getString(R.string.reservations_nombre, liste.size()));

        boolean filtre = !actifs.isEmpty() || risqueChoisi() != null || etRecherche.length() > 0;
        findViewById(R.id.btnEffacer).setVisibility(filtre ? View.VISIBLE : View.GONE);
        findViewById(R.id.pointFiltres).setVisibility(actifs.isEmpty() ? View.GONE : View.VISIBLE);
        findViewById(R.id.vueVide).setVisibility(liste.isEmpty() ? View.VISIBLE : View.GONE);
        findViewById(R.id.listeReservations).setVisibility(liste.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void effacerFiltres() {
        hotel = 0;
        statut = 0;
        periode = 0;
        dateIso = "";
        etRecherche.setText("");
        spRisque.setSelection(0);
        charger();
    }

    private void ouvrirFiltres() {
        View v = LayoutInflater.from(this).inflate(R.layout.dialogue_filtres, null);
        Spinner spHotel = v.findViewById(R.id.spFiltreHotel);
        Spinner spStatut = v.findViewById(R.id.spFiltreStatut);
        Spinner spDate = v.findViewById(R.id.spFiltreDate);
        Ui.remplir(spHotel, DashboardActivity.HOTELS);
        Ui.remplir(spStatut, STATUTS);
        Ui.remplir(spDate, PERIODES);
        spHotel.setSelection(hotel);
        spStatut.setSelection(statut);
        spDate.setSelection(periode);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reservations_filtres)
                .setView(v)
                .setNegativeButton(R.string.annuler, null)
                .setPositiveButton(R.string.filtre_appliquer, (d, w) -> {
                    hotel = spHotel.getSelectedItemPosition();
                    statut = spStatut.getSelectedItemPosition();
                    int p = spDate.getSelectedItemPosition();
                    if (p == ReservationRepository.DATE_PRECISE) {
                        choisirDate();
                    } else {
                        periode = p;
                        charger();
                    }
                })
                .show();
    }

    private void choisirDate() {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (vue, a, m, j) -> {
            periode = ReservationRepository.DATE_PRECISE;
            dateIso = String.format(Locale.FRANCE, "%04d-%02d-%02d", a, m + 1, j);
            dateAffichee = String.format(Locale.FRANCE, "%02d/%02d/%04d", j, m + 1, a);
            charger();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    /** Appui long : PopupMenu. */
    private void menuContextuel(View ancre, Reservation r) {
        PopupMenu popup = new PopupMenu(this, ancre);
        popup.getMenuInflater().inflate(R.menu.popup_reservation, popup.getMenu());
        popup.getMenu().findItem(R.id.popup_confirmer).setVisible(Statut.EN_ATTENTE.equals(r.statut));
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.popup_details) {
                ouvrirDetail(r.id);
            } else if (id == R.id.popup_confirmer) {
                changerStatut(r, Statut.CONFIRMEE);
            } else if (id == R.id.popup_supprimer) {
                confirmerSuppression(r);
            }
            return true;
        });
        popup.show();
    }

    /** PATCH reservations/{id}/status/ puis rechargement de la liste. */
    private void changerStatut(Reservation r, String nouveau) {
        try {
            org.json.JSONObject corps = new org.json.JSONObject();
            corps.put("status", Statut.code(nouveau));
            appeler("PATCH", "reservations/" + r.id + "/status/", corps, json -> {
                Toast.makeText(this, getString(R.string.statut_modifie, nouveau), Toast.LENGTH_SHORT).show();
                chargerReservations(this::charger);
            });
        } catch (Exception ignore) {
            // JSONObject.put ne peut pas échouer ici
        }
    }

    private void confirmerSuppression(Reservation r) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.supprimer_titre)
                .setMessage(getString(R.string.supprimer_message, r.numero()))
                .setNegativeButton(R.string.annuler, null)
                .setPositiveButton(R.string.supprimer, (d, w) -> {
                    // DELETE reservations/{id}/ : seul le gestionnaire peut supprimer
                    appeler("DELETE", "reservations/" + r.id + "/", null, json -> {
                        Toast.makeText(this, R.string.reservation_supprimee, Toast.LENGTH_SHORT).show();
                        chargerReservations(this::charger);
                    });
                })
                .show();
    }

    private void ouvrirDetail(int id) {
        Intent i = new Intent(this, DetailReservationActivity.class);
        i.putExtra(Reservation.EXTRA_ID, id);
        startActivity(i);
    }
}
