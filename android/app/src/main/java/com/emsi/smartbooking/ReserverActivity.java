/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : ReserverActivity.java
 * Responsable : MAAROUF Qamar
 * Rôle        : espace client — nouvelle réservation : hôtel, dates, voyageurs, chambre libre (Django)
 */
package com.emsi.smartbooking;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class ReserverActivity extends EcranConnecte {

    private Spinner spHotel, spChambre;
    private TextInputLayout tilArrivee, tilDepart, tilAdultes;
    private TextInputEditText etArrivee, etDepart, etAdultes, etEnfants, etBebes, etDemandes;
    private RadioGroup rgDepot;
    private CheckBox cbParking;

    private final ArrayList<Integer> idsHotels = new ArrayList<>();
    private final ArrayList<Integer> idsChambres = new ArrayList<>();
    private String arrivee = "", depart = "";   // dates au format de Django : aaaa-mm-jj

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!session.estOuverte()) return;
        setContentView(R.layout.activity_reserver);
        installerToolbar(getString(R.string.reserver_titre), getString(R.string.app_name), true);

        spHotel = findViewById(R.id.spHotel);
        spChambre = findViewById(R.id.spChambre);
        tilArrivee = findViewById(R.id.tilArrivee);
        tilDepart = findViewById(R.id.tilDepart);
        tilAdultes = findViewById(R.id.tilAdultes);
        etArrivee = findViewById(R.id.etArrivee);
        etDepart = findViewById(R.id.etDepart);
        etAdultes = findViewById(R.id.etAdultes);
        etEnfants = findViewById(R.id.etEnfants);
        etBebes = findViewById(R.id.etBebes);
        etDemandes = findViewById(R.id.etDemandes);
        rgDepot = findViewById(R.id.rgDepot);
        cbParking = findViewById(R.id.cbParking);
        Ui.remplir(spChambre, new String[0]);

        // Rotation de l'écran : on garde les dates choisies
        if (savedInstanceState != null) {
            arrivee = savedInstanceState.getString("arrivee", "");
            depart = savedInstanceState.getString("depart", "");
            etArrivee.setText(Reservation.jjmmaaaa(arrivee));
            etDepart.setText(Reservation.jjmmaaaa(depart));
        } else {
            etAdultes.setText("2");
            etEnfants.setText("0");
            etBebes.setText("0");
        }

        etArrivee.setOnClickListener(v -> choisirDate(true));
        etDepart.setOnClickListener(v -> choisirDate(false));
        findViewById(R.id.btnChambres).setOnClickListener(v -> chercherChambres());
        findViewById(R.id.btnReserver).setOnClickListener(v -> reserver());

        // GET hotels/ : la liste des hôtels pour le Spinner
        appeler("GET", "hotels/", null, json -> {
            JSONArray hotels = (JSONArray) json;
            String[] noms = new String[hotels.length()];
            for (int i = 0; i < hotels.length(); i++) {
                JSONObject h = hotels.getJSONObject(i);
                idsHotels.add(h.getInt("id"));
                noms[i] = h.getString("name") + " · " + h.getString("city");
            }
            Ui.remplir(spHotel, noms);
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("arrivee", arrivee);
        outState.putString("depart", depart);
    }

    private void choisirDate(boolean estArrivee) {
        Calendar c = Calendar.getInstance();
        DatePickerDialog d = new DatePickerDialog(this, (v, a, m, j) -> {
            String iso = String.format(Locale.FRANCE, "%04d-%02d-%02d", a, m + 1, j);
            if (estArrivee) {
                arrivee = iso;
                etArrivee.setText(Reservation.jjmmaaaa(iso));
                tilArrivee.setError(null);
            } else {
                depart = iso;
                etDepart.setText(Reservation.jjmmaaaa(iso));
                tilDepart.setError(null);
            }
            Ui.remplir(spChambre, new String[0]);   // les dates ont changé : chercher à nouveau
            idsChambres.clear();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        d.getDatePicker().setMinDate(c.getTimeInMillis() - 1000);   // pas de date passée
        d.show();
    }

    private int nombre(TextInputEditText et) {
        try {
            return Integer.parseInt(LoginActivity.texte(et));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private boolean formulaireValide() {
        tilArrivee.setError(arrivee.isEmpty() ? getString(R.string.erreur_obligatoire) : null);
        tilDepart.setError(depart.isEmpty() || depart.compareTo(arrivee) <= 0 ? getString(R.string.erreur_depart) : null);
        tilAdultes.setError(nombre(etAdultes) < 1 ? getString(R.string.erreur_adultes) : null);
        return tilArrivee.getError() == null && tilDepart.getError() == null
                && tilAdultes.getError() == null && spHotel.getSelectedItemPosition() >= 0;
    }

    /** GET hotels/{id}/available-rooms/ : les chambres libres pour ces dates et ce nombre de personnes. */
    private void chercherChambres() {
        if (!formulaireValide()) return;
        int voyageurs = nombre(etAdultes) + nombre(etEnfants) + nombre(etBebes);
        String chemin = "hotels/" + idsHotels.get(spHotel.getSelectedItemPosition()) + "/available-rooms/"
                + "?arrival_date=" + arrivee + "&departure_date=" + depart + "&guests=" + voyageurs;
        appeler("GET", chemin, null, json -> {
            JSONArray chambres = (JSONArray) json;
            idsChambres.clear();
            String[] noms = new String[chambres.length()];
            for (int i = 0; i < chambres.length(); i++) {
                JSONObject ch = chambres.getJSONObject(i);
                idsChambres.add(ch.getInt("id"));
                noms[i] = "Chambre " + ch.getString("number") + " · " + ch.getString("room_type")
                        + " · " + ch.getString("price_per_night") + " € / nuit";
            }
            Ui.remplir(spChambre, noms);
            Toast.makeText(this, noms.length == 0 ? "Aucune chambre libre pour ces dates."
                    : noms.length + " chambre(s) disponible(s).", Toast.LENGTH_SHORT).show();
        });
    }

    private void reserver() {
        if (!formulaireValide()) return;
        int position = spChambre.getSelectedItemPosition();
        if (position < 0 || position >= idsChambres.size()) {
            Toast.makeText(this, "Cherchez d'abord une chambre disponible.", Toast.LENGTH_SHORT).show();
            return;
        }
        int idDepot = rgDepot.getCheckedRadioButtonId();
        int depot = idDepot == R.id.rbNonRemboursable ? 1 : idDepot == R.id.rbRemboursable ? 2 : 0;
        try {
            JSONObject corps = new JSONObject();
            corps.put("room", idsChambres.get(position));
            corps.put("arrival_date", arrivee);
            corps.put("departure_date", depart);
            corps.put("adults", nombre(etAdultes));
            corps.put("children", nombre(etEnfants));
            corps.put("babies", nombre(etBebes));
            corps.put("deposit_type", Reservation.CODES_DEPOT[depot]);
            corps.put("parking_required", cbParking.isChecked());
            corps.put("special_requests", LoginActivity.texte(etDemandes));

            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.reserver_confirmer)
                    .setMessage(spChambre.getSelectedItem() + "\nDu " + Reservation.jjmmaaaa(arrivee)
                            + " au " + Reservation.jjmmaaaa(depart) + "\nLe prix total est calculé par le serveur.")
                    .setNegativeButton(R.string.annuler, null)
                    .setPositiveButton(R.string.reserver_bouton, (d, w) ->
                            // POST reservations/create/ : Django enregistre la réservation (statut « en attente »)
                            appeler("POST", "reservations/create/", corps, json -> {
                                JSONObject r = (JSONObject) json;
                                Toast.makeText(this, "Réservation créée. Total : " + r.optString("total_price")
                                        + " €", Toast.LENGTH_LONG).show();
                                finish();   // retour à « Mes réservations », qui se recharge
                            }))
                    .show();
        } catch (Exception ignore) {
            // JSONObject.put ne peut pas échouer ici
        }
    }
}
