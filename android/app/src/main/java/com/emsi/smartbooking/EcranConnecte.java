/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : EcranConnecte.java
 * Responsable : CHEIKH Mahmoud
 * Rôle        : base commune des écrans après la connexion : session, barre d'outils, menu,
 *               déconnexion et appels au serveur Django.
 */
package com.emsi.smartbooking;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.emsi.smartbooking.data.Api;
import com.emsi.smartbooking.data.ReservationRepository;
import com.emsi.smartbooking.data.Session;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

public abstract class EcranConnecte extends AppCompatActivity {

    protected Session session;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (!session.estOuverte()) {        // pas connecté : retour à la connexion
            allerAuLogin();
        }
    }

    /** Appelle Django ; en cas d'erreur, affiche le message (et retourne à la connexion si la session a expiré). */
    protected void appeler(String methode, String chemin, JSONObject corps, Api.Reponse ok) {
        appeler(methode, chemin, corps, ok, null);
    }

    /** Même chose, et siErreur est lancé en cas d'erreur (ex. réactiver un bouton). */
    protected void appeler(String methode, String chemin, JSONObject corps, Api.Reponse ok, Runnable siErreur) {
        Api.appeler(this, methode, chemin, corps, session.jeton(), ok, (code, message) -> {
            if (isFinishing()) return;
            if (siErreur != null) siErreur.run();
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            if (code == 401) {
                session.fermer();
                allerAuLogin();
            }
        });
    }

    /** Recharge toutes les réservations depuis Django, puis lance « ensuite ». */
    protected void chargerReservations(Runnable ensuite) {
        appeler("GET", "reservations/", null, json -> {
            ReservationRepository.remplir((JSONArray) json);
            ensuite.run();
        });
    }

    /** Toolbar bleu nuit ; retour = flèche (sauf sur le premier écran). */
    protected void installerToolbar(String titre, String sousTitre, boolean retour) {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(titre);
            getSupportActionBar().setSubtitle(sousTitre);
            getSupportActionBar().setDisplayHomeAsUpEnabled(retour);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_dashboard, menu);
        boolean tableauDeBord = this instanceof DashboardActivity;
        boolean client = !session.estGestionnaire();
        menu.findItem(R.id.menu_dashboard).setVisible(!tableauDeBord && !client);
        menu.findItem(R.id.menu_notifications).setVisible(tableauDeBord);
        menu.findItem(R.id.menu_profil).setVisible(tableauDeBord || this instanceof ClientActivity);
        menu.findItem(R.id.menu_statistiques).setVisible(!client && !(this instanceof StatistiquesActivity));
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        if (id == R.id.menu_dashboard) {
            Intent i = new Intent(this, DashboardActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            return true;
        }
        if (id == R.id.menu_statistiques) {
            Intent i = new Intent(this, StatistiquesActivity.class);
            i.putExtra(DashboardActivity.EXTRA_HOTEL, hotelChoisi());   // putExtra("hotel")
            startActivity(i);
            return true;
        }
        if (id == R.id.menu_profil) {
            profil();
            return true;
        }
        if (id == R.id.menu_a_propos) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.a_propos_titre)
                    .setMessage(R.string.a_propos_texte)
                    .setPositiveButton(R.string.ok, null)
                    .show();
            return true;
        }
        if (id == R.id.menu_deconnexion) {
            confirmerDeconnexion();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** Hôtel à transmettre aux Statistiques (0 = tous) ; le tableau de bord donne celui de son Spinner. */
    protected int hotelChoisi() {
        return 0;
    }

    protected void profil() {
        com.emsi.smartbooking.data.Admin a = session.admin();
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.profil_titre)
                .setMessage(a.nomComplet + "\n" + a.email + "\n\nIdentifiant : " + a.identifiant + "\nRôle : " + a.role)
                .setPositiveButton(R.string.fermer, null)
                .setNegativeButton(R.string.deconnexion, (d, w) -> confirmerDeconnexion())
                .show();
    }

    protected void confirmerDeconnexion() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.deconnexion_titre)
                .setMessage(R.string.deconnexion_message)
                .setNegativeButton(R.string.annuler, null)
                .setPositiveButton(R.string.deconnexion, (d, w) -> {
                    session.fermer();
                    allerAuLogin();
                })
                .show();
    }

    private void allerAuLogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
