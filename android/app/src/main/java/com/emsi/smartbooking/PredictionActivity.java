/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : PredictionActivity.java
 * Responsable : MAAROUF Qamar
 * Rôle        : écran 3 — prédiction d'annulation d'une réservation avec le Gradient Boosting (Django).
 *               Django calcule seul les variables de la réservation (dates, nuits, voyageurs, prix,
 *               dépôt, parking, historique, météo) ; ce formulaire donne les 7 autres variables importantes.
 */
package com.emsi.smartbooking;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.Toast;

import com.emsi.smartbooking.data.ReservationRepository;
import com.google.android.material.button.MaterialButton;

import org.json.JSONObject;

import java.util.ArrayList;

public class PredictionActivity extends EcranConnecte {

    // Choix affichés (labels) et codes envoyés au modèle (même ordre) : valeurs fréquentes du dataset
    static final String[] PAYS = {"Portugal", "Royaume-Uni", "France", "Espagne", "Allemagne", "Italie",
            "Irlande", "Belgique", "Brésil", "Pays-Bas", "États-Unis", "Suisse", "Autre pays"};
    static final String[] CODES_PAYS = {"PRT", "GBR", "FRA", "ESP", "DEU", "ITA",
            "IRL", "BEL", "BRA", "NLD", "USA", "CHE", "OTHER"};

    static final String[] AGENCES = {"Aucune agence", "Agence n° 9", "Agence n° 240", "Agence n° 14",
            "Agence n° 7", "Agence n° 250", "Autre agence"};
    static final int[] CODES_AGENCE = {0, 9, 240, 14, 7, 250, 999};

    static final String[] SEGMENTS = {"Agence en ligne", "Agence hors ligne", "Réservation directe",
            "Groupe", "Entreprise"};
    static final String[] CODES_SEGMENT = {"Online TA", "Offline TA/TO", "Direct", "Groups", "Corporate"};
    // Le canal de distribution découle du segment
    static final String[] CODES_CANAL = {"TA/TO", "TA/TO", "Direct", "TA/TO", "Corporate"};

    static final String[] CHAMBRES = {"Type A", "Type B", "Type C", "Type D", "Type E", "Type F", "Type G"};
    static final String[] CODES_CHAMBRE = {"A", "B", "C", "D", "E", "F", "G"};

    static final String[] DEMANDES = {"0", "1", "2", "3", "4", "5"};

    private final ReservationRepository depot = new ReservationRepository();
    private final ArrayList<Reservation> actives = new ArrayList<>();

    private Spinner spReservation, spPays, spAgence, spSegment, spChambre, spDemandes;
    private RadioGroup rgClient, rgRepas;
    private MaterialButton btnPredire;
    private ProgressBar chargement;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!session.estOuverte()) return;
        setContentView(R.layout.activity_prediction);
        installerToolbar(getString(R.string.prediction_titre), getString(R.string.app_name), true);

        spReservation = findViewById(R.id.spReservation);
        spPays = findViewById(R.id.spPays);
        spAgence = findViewById(R.id.spAgence);
        spSegment = findViewById(R.id.spSegment);
        spChambre = findViewById(R.id.spChambre);
        spDemandes = findViewById(R.id.spDemandes);
        rgClient = findViewById(R.id.rgClient);
        rgRepas = findViewById(R.id.rgRepas);
        btnPredire = findViewById(R.id.btnPredire);
        chargement = findViewById(R.id.chargement);

        Ui.remplir(spPays, PAYS);
        Ui.remplir(spAgence, AGENCES);
        Ui.remplir(spSegment, SEGMENTS);
        Ui.remplir(spChambre, CHAMBRES);
        Ui.remplir(spDemandes, DEMANDES);

        btnPredire.setOnClickListener(v -> predire());

        // Réservations actives (en attente ou confirmées) venant de Django
        int choisie = getIntent().getIntExtra(Reservation.EXTRA_ID, -1);   // getIntExtra("booking_id")
        chargerReservations(() -> {
            actives.clear();
            ArrayList<String> labels = new ArrayList<>();
            for (Reservation r : depot.toutes()) {
                if (Statut.EN_ATTENTE.equals(r.statut) || Statut.CONFIRMEE.equals(r.statut)) {
                    actives.add(r);
                    labels.add(r.numero() + " · " + r.nomClient + " · " + r.hotelCourt() + " · " + r.dateArrivee);
                }
            }
            Ui.remplir(spReservation, labels.toArray(new String[0]));
            for (int i = 0; i < actives.size(); i++) {
                if (actives.get(i).id == choisie && savedInstanceState == null) spReservation.setSelection(i);
            }
            if (actives.isEmpty()) Toast.makeText(this, "Aucune réservation active.", Toast.LENGTH_LONG).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        attente(false);    // retour depuis le Résultat : le bouton redevient actif
    }

    private void predire() {
        int position = spReservation.getSelectedItemPosition();
        if (position < 0 || position >= actives.size()) {
            Toast.makeText(this, "Choisissez une réservation.", Toast.LENGTH_SHORT).show();
            return;
        }
        Reservation r = actives.get(position);
        int segment = spSegment.getSelectedItemPosition();
        RadioButton client = findViewById(rgClient.getCheckedRadioButtonId());
        RadioButton repas = findViewById(rgRepas.getCheckedRadioButtonId());

        try {
            // Les 8 variables du formulaire (le canal vient du segment)
            JSONObject variables = new JSONObject();
            variables.put("country", CODES_PAYS[spPays.getSelectedItemPosition()]);
            variables.put("agent", CODES_AGENCE[spAgence.getSelectedItemPosition()]);
            variables.put("market_segment", CODES_SEGMENT[segment]);
            variables.put("distribution_channel", CODES_CANAL[segment]);
            variables.put("customer_type", client.getTag().toString());
            variables.put("meal", repas.getTag().toString());
            variables.put("reserved_room_type", CODES_CHAMBRE[spChambre.getSelectedItemPosition()]);
            variables.put("total_of_special_requests", spDemandes.getSelectedItemPosition());

            JSONObject corps = new JSONObject();
            corps.put("model_name", "gradient_boosting");
            corps.put("input_data", variables);

            attente(true);   // bouton désactivé : pas de double envoi
            // POST predictions/reservations/{id}/predict/ : Django ajoute les variables de la réservation,
            // applique le Gradient Boosting et enregistre la prédiction
            appeler("POST", "predictions/reservations/" + r.id + "/predict/", corps, json -> {
                JSONObject p = (JSONObject) json;
                Intent i = new Intent(this, ResultatActivity.class);
                i.putExtra(Reservation.EXTRA_ID, r.id);
                i.putExtra(ResultatActivity.EXTRA_PROBA, p.optDouble("probability"));
                i.putExtra(ResultatActivity.EXTRA_CLIENT, r.nomClient);
                i.putExtra(ResultatActivity.EXTRA_HOTEL, r.hotelCourt() + " · arrivée le " + r.dateArrivee);
                i.putExtra(ResultatActivity.EXTRA_RESUME, new String[]{
                        "Pays", PAYS[spPays.getSelectedItemPosition()],
                        "Agence", AGENCES[spAgence.getSelectedItemPosition()],
                        "Segment", SEGMENTS[segment],
                        "Type de client", client.getText().toString(),
                        "Formule repas", repas.getText().toString(),
                        "Chambre réservée", CHAMBRES[spChambre.getSelectedItemPosition()],
                        "Demandes spéciales", DEMANDES[spDemandes.getSelectedItemPosition()],
                        "Nuits", String.valueOf(r.nuits()),
                        "Voyageurs", r.voyageurs(),
                        "Dépôt", Reservation.DEPOTS[r.depot],
                        "Parking", r.parking ? "Oui" : "Non"});
                startActivity(i);
            }, () -> attente(false));
        } catch (Exception e) {
            attente(false);
        }
    }

    private void attente(boolean oui) {
        btnPredire.setEnabled(!oui);
        btnPredire.setText(oui ? "" : getString(R.string.prediction_bouton));
        if (oui) btnPredire.setIcon(null); else btnPredire.setIconResource(R.drawable.ic_insights);
        chargement.setVisibility(oui ? View.VISIBLE : View.GONE);
    }
}
