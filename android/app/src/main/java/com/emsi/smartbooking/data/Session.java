/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : data/Session.java
 * Responsable : CHEIKH Mahmoud
 * Rôle        : l'utilisateur connecté et son jeton Django (SharedPreferences), « Se souvenir de moi »
 */
package com.emsi.smartbooking.data;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

public class Session {

    private static final String FICHIER = "session_smartbooking";
    private final SharedPreferences prefs;

    public Session(Context contexte) {
        prefs = contexte.getApplicationContext().getSharedPreferences(FICHIER, Context.MODE_PRIVATE);
    }

    /** Enregistre la réponse de Django après la connexion : {"access": ..., "user": {...}}. */
    public void ouvrir(JSONObject reponse) {
        JSONObject u = reponse.optJSONObject("user");
        if (u == null) u = new JSONObject();
        String nom = (u.optString("first_name") + " " + u.optString("last_name")).trim();
        prefs.edit()
                .putString("jeton", reponse.optString("access"))
                .putLong("id", u.optLong("id", -1))
                .putString("nom", nom.isEmpty() ? u.optString("username") : nom)
                .putString("identifiant", u.optString("username"))
                .putString("email", u.optString("email"))
                .putString("role", u.optString("role"))
                .apply();
    }

    public void fermer() {
        prefs.edit().remove("jeton").remove("id").remove("nom").remove("identifiant")
                .remove("email").remove("role").apply();
    }

    public boolean estOuverte() {
        return !jeton().isEmpty();
    }

    public String jeton() {
        return prefs.getString("jeton", "");
    }

    /** true = gestionnaire (tableau de bord), false = client (espace client). */
    public boolean estGestionnaire() {
        return "manager".equals(prefs.getString("role", ""));
    }

    public Admin admin() {
        Admin a = new Admin();
        a.id = prefs.getLong("id", -1);
        a.nomComplet = prefs.getString("nom", "");
        a.identifiant = prefs.getString("identifiant", "");
        a.email = prefs.getString("email", "");
        a.role = estGestionnaire() ? "Gestionnaire" : "Client";
        a.hotel = 0;
        return a;
    }

    public void memoriser(String identifiant) {
        prefs.edit().putString("memorise", identifiant).apply();
    }

    public void oublier() {
        prefs.edit().remove("memorise").apply();
    }

    public String identifiantMemorise() {
        return prefs.getString("memorise", "");
    }

    // Rappels planifiés (gardés sur le téléphone) : « 14/06/2027 à 10:30 » par réservation

    public void ajouterRappel(int reservationId, String texte) {
        String actuels = prefs.getString("rappel_" + reservationId, "");
        prefs.edit().putString("rappel_" + reservationId, actuels.isEmpty() ? texte : actuels + "|" + texte).apply();
    }

    public String[] rappels(int reservationId) {
        String t = prefs.getString("rappel_" + reservationId, "");
        return t.isEmpty() ? new String[0] : t.split("\\|");
    }
}
