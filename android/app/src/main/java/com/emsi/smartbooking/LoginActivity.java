/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : LoginActivity.java
 * Responsable : CHEIKH Mahmoud
 * Rôle        : écran 1 — connexion (Django) et création d'un compte client
 */
package com.emsi.smartbooking;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.emsi.smartbooking.data.Api;
import com.emsi.smartbooking.data.Session;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONObject;

public class LoginActivity extends AppCompatActivity {

    /** Clé de l'extra envoyé à l'écran suivant : putExtra("username"). */
    public static final String EXTRA_USERNAME = "username";

    // Connexion
    private TextInputLayout tilIdentifiant, tilMotDePasse;
    private TextInputEditText etIdentifiant, etMotDePasse;
    private CheckBox cbSouvenir;
    private MaterialButton btnConnexion;
    private ProgressBar chargement;
    private TextView tvErreur;

    // Création d'un compte client (carte cachée au départ)
    private View carteConnexion, carteInscription, lienInscription;
    private TextInputLayout tilNom, tilEmail, tilNouvelIdentifiant, tilMdp, tilConfirmation;
    private TextInputEditText etNom, etEmail, etNouvelIdentifiant, etMdp, etConfirmation;
    private MaterialButton btnCreer;
    private ProgressBar chargementInscription;
    private TextView tvErreurInscription;

    private Session session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        setTheme(R.style.Theme_SmartBooking_Login);
        super.onCreate(savedInstanceState);
        session = new Session(this);
        if (session.estOuverte()) {           // déjà connecté : écran suivant directement
            ouvrirEcranSuivant();
            return;
        }
        setContentView(R.layout.activity_login);

        tilIdentifiant = findViewById(R.id.tilIdentifiant);
        tilMotDePasse = findViewById(R.id.tilMotDePasse);
        etIdentifiant = findViewById(R.id.etIdentifiant);
        etMotDePasse = findViewById(R.id.etMotDePasse);
        cbSouvenir = findViewById(R.id.cbSouvenir);
        btnConnexion = findViewById(R.id.btnConnexion);
        chargement = findViewById(R.id.chargement);
        tvErreur = findViewById(R.id.tvErreur);

        carteConnexion = findViewById(R.id.carteConnexion);
        carteInscription = findViewById(R.id.carteInscription);
        lienInscription = findViewById(R.id.lienInscription);
        tilNom = findViewById(R.id.tilNom);
        tilEmail = findViewById(R.id.tilEmail);
        tilNouvelIdentifiant = findViewById(R.id.tilNouvelIdentifiant);
        tilMdp = findViewById(R.id.tilMdp);
        tilConfirmation = findViewById(R.id.tilConfirmation);
        etNom = findViewById(R.id.etNom);
        etEmail = findViewById(R.id.etEmail);
        etNouvelIdentifiant = findViewById(R.id.etNouvelIdentifiant);
        etMdp = findViewById(R.id.etMdp);
        etConfirmation = findViewById(R.id.etConfirmation);
        btnCreer = findViewById(R.id.btnCreer);
        chargementInscription = findViewById(R.id.chargementInscription);
        tvErreurInscription = findViewById(R.id.tvErreurInscription);

        String memorise = session.identifiantMemorise();
        if (savedInstanceState == null && !memorise.isEmpty()) {
            etIdentifiant.setText(memorise);
            cbSouvenir.setChecked(true);
        }
        Ui.effacerErreurs(this, R.id.tilIdentifiant, R.id.tilMotDePasse, R.id.tilNom, R.id.tilEmail,
                R.id.tilNouvelIdentifiant, R.id.tilMdp, R.id.tilConfirmation);

        btnConnexion.setOnClickListener(v -> seConnecter());
        etMotDePasse.setOnEditorActionListener((v, action, e) -> {
            if (action == EditorInfo.IME_ACTION_DONE) {
                seConnecter();
                return true;
            }
            return false;
        });
        findViewById(R.id.tvOublie).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.login_oublie_titre)
                .setMessage(R.string.login_oublie_texte)
                .setPositiveButton(R.string.ok, null)
                .show());
        lienInscription.setOnClickListener(v -> afficherInscription(true));
        findViewById(R.id.btnRetourConnexion).setOnClickListener(v -> afficherInscription(false));
        btnCreer.setOnClickListener(v -> creerCompte());

        // Bouton Retour du téléphone : ferme d'abord le formulaire de création de compte
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (carteInscription.getVisibility() == View.VISIBLE) {
                    afficherInscription(false);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });

        // Rotation : on garde le formulaire affiché
        if (savedInstanceState != null && savedInstanceState.getBoolean("inscription")) {
            afficherInscription(true);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (carteInscription != null) outState.putBoolean("inscription", carteInscription.getVisibility() == View.VISIBLE);
    }

    // ---------- Connexion ----------

    private void seConnecter() {
        String identifiant = texte(etIdentifiant);
        String motDePasse = texte(etMotDePasse);
        tilIdentifiant.setError(identifiant.isEmpty() ? getString(R.string.login_erreur_vide) : null);
        tilMotDePasse.setError(motDePasse.isEmpty() ? getString(R.string.login_erreur_vide) : null);
        tvErreur.setVisibility(View.GONE);
        if (identifiant.isEmpty() || motDePasse.isEmpty()) {
            Toast.makeText(this, R.string.login_toast_vide, Toast.LENGTH_SHORT).show();
            return;
        }
        attente(true);
        try {
            JSONObject corps = new JSONObject();
            corps.put("username", identifiant);
            corps.put("password", motDePasse);
            // POST auth/login/ : Django renvoie le jeton (access) et l'utilisateur (user)
            Api.appeler(this, "POST", "auth/login/", corps, "", json -> {
                attente(false);
                session.ouvrir((JSONObject) json);
                if (cbSouvenir.isChecked()) session.memoriser(identifiant);
                else session.oublier();
                ouvrirEcranSuivant();
            }, (code, message) -> {
                attente(false);
                tvErreur.setVisibility(View.VISIBLE);
                Toast.makeText(this, code == 0 ? message : getString(R.string.login_erreur), Toast.LENGTH_LONG).show();
            });
        } catch (Exception e) {
            attente(false);
        }
    }

    /** Gestionnaire -> tableau de bord ; client -> espace client. */
    private void ouvrirEcranSuivant() {
        Intent intent = new Intent(this, session.estGestionnaire() ? DashboardActivity.class : ClientActivity.class);
        intent.putExtra(EXTRA_USERNAME, session.admin().nomComplet);   // putExtra("username")
        startActivity(intent);
        finish();
    }

    private void attente(boolean oui) {
        btnConnexion.setEnabled(!oui);
        btnConnexion.setText(oui ? "" : getString(R.string.login_bouton));
        chargement.setVisibility(oui ? View.VISIBLE : View.GONE);
    }

    // ---------- Création d'un compte client ----------

    /** Montre le formulaire de création à la place de la carte de connexion (ou l'inverse). */
    private void afficherInscription(boolean oui) {
        carteConnexion.setVisibility(oui ? View.GONE : View.VISIBLE);
        lienInscription.setVisibility(oui ? View.GONE : View.VISIBLE);
        carteInscription.setVisibility(oui ? View.VISIBLE : View.GONE);
        ((ImageView) findViewById(R.id.ivFond)).setImageResource(oui ? R.drawable.fond_lobby_vagues : R.drawable.fond_lobby);
        ((ScrollView) findViewById(R.id.defilement)).smoothScrollTo(0, 0);
    }

    private void creerCompte() {
        tvErreurInscription.setVisibility(View.GONE);
        String nom = texte(etNom);
        String email = texte(etEmail);
        String identifiant = texte(etNouvelIdentifiant);
        String mdp = texte(etMdp);
        String confirmation = texte(etConfirmation);

        boolean ok = true;
        ok &= erreur(tilNom, nom.length() < 3 ? "Nom trop court" : null);
        ok &= erreur(tilEmail, !Patterns.EMAIL_ADDRESS.matcher(email).matches() ? "Adresse e-mail invalide" : null);
        ok &= erreur(tilNouvelIdentifiant, !identifiant.matches("[A-Za-z0-9._-]{3,30}")
                ? "3 à 30 caractères : lettres, chiffres, . _ -" : null);
        ok &= erreur(tilMdp, mdp.length() < 8 ? getString(R.string.inscription_mdp_aide) : null);
        ok &= erreur(tilConfirmation, !mdp.equals(confirmation) ? "Les mots de passe ne correspondent pas" : null);
        if (!ok) {
            Toast.makeText(this, R.string.erreur_formulaire, Toast.LENGTH_SHORT).show();
            return;
        }

        attenteInscription(true);
        try {
            // Le nom complet est coupé en prénom + nom
            int espace = nom.indexOf(' ');
            JSONObject corps = new JSONObject();
            corps.put("username", identifiant);
            corps.put("email", email);
            corps.put("first_name", espace > 0 ? nom.substring(0, espace) : nom);
            corps.put("last_name", espace > 0 ? nom.substring(espace + 1) : "");
            corps.put("password", mdp);
            corps.put("password_confirm", confirmation);
            // POST auth/register/ : Django crée un compte avec le rôle client
            Api.appeler(this, "POST", "auth/register/", corps, "", json -> {
                attenteInscription(false);
                Toast.makeText(this, getString(R.string.inscription_ok, nom), Toast.LENGTH_LONG).show();
                for (TextInputEditText et : new TextInputEditText[]{etNom, etEmail, etNouvelIdentifiant, etMdp, etConfirmation}) {
                    et.setText("");
                }
                etIdentifiant.setText(identifiant);    // prêt à se connecter avec le nouveau compte
                etMotDePasse.setText("");
                afficherInscription(false);
            }, (code, message) -> {
                attenteInscription(false);
                tvErreurInscription.setText(message);
                tvErreurInscription.setVisibility(View.VISIBLE);
            });
        } catch (Exception e) {
            attenteInscription(false);
        }
    }

    private boolean erreur(TextInputLayout til, String message) {
        til.setError(message);
        return message == null;
    }

    private void attenteInscription(boolean oui) {
        btnCreer.setEnabled(!oui);
        btnCreer.setText(oui ? "" : getString(R.string.inscription_bouton));
        if (oui) btnCreer.setIcon(null); else btnCreer.setIconResource(R.drawable.ic_person_add);
        chargementInscription.setVisibility(oui ? View.VISIBLE : View.GONE);
    }

    static String texte(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
