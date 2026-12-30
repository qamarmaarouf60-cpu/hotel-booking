/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : data/Api.java
 * Responsable : CHEIKH Mahmoud
 * Rôle        : envoie une requête au serveur Django et renvoie la réponse JSON à l'écran.
 *               Android interdit le réseau sur le fil de l'écran : la requête part dans un Thread,
 *               puis runOnUiThread revient sur l'écran pour afficher le résultat.
 */
package com.emsi.smartbooking.data;

import android.app.Activity;

import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public final class Api {

    // 10.0.2.2 = l'ordinateur vu depuis l'émulateur (Django lancé avec runserver 127.0.0.1:8000)
    public static final String ADRESSE = "http://10.0.2.2:8000/api/";

    /** Réponse reçue : un JSONObject ou un JSONArray. */
    public interface Reponse {
        void recue(Object json) throws Exception;
    }

    /** Erreur : code HTTP (0 = serveur éteint) et message à afficher. */
    public interface Erreur {
        void recue(int code, String message);
    }

    private Api() {
    }

    /** methode : "GET", "POST", "PATCH" ou "DELETE" ; corps : null s'il n'y a rien à envoyer. */
    public static void appeler(Activity ecran, String methode, String chemin, JSONObject corps,
                               String jeton, Reponse ok, Erreur ko) {
        new Thread(() -> {
            int code;
            String texte;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(ADRESSE + chemin).openConnection();
                c.setRequestMethod(methode);
                c.setConnectTimeout(5000);
                c.setRequestProperty("Content-Type", "application/json");
                if (!jeton.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + jeton);
                if (corps != null) {
                    c.setDoOutput(true);
                    OutputStream os = c.getOutputStream();
                    os.write(corps.toString().getBytes("UTF-8"));
                    os.close();
                }
                code = c.getResponseCode();
                texte = lire(code >= 400 ? c.getErrorStream() : c.getInputStream());
            } catch (Exception e) {
                code = 0;
                texte = "Serveur injoignable : lancez Django (runserver).";
            }
            int codeFinal = code;
            String reponse = texte;
            ecran.runOnUiThread(() -> {
                if (codeFinal >= 200 && codeFinal < 300) {
                    try {
                        ok.recue(reponse.isEmpty() ? new JSONObject() : new JSONTokener(reponse).nextValue());
                    } catch (Exception e) {
                        ko.recue(codeFinal, "Réponse du serveur invalide.");
                    }
                } else {
                    ko.recue(codeFinal, message(codeFinal, reponse));
                }
            });
        }).start();
    }

    private static String lire(InputStream flux) throws Exception {
        if (flux == null) return "";
        BufferedReader br = new BufferedReader(new InputStreamReader(flux, "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String ligne;
        while ((ligne = br.readLine()) != null) sb.append(ligne);
        br.close();
        return sb.toString();
    }

    /** Django renvoie souvent {"detail": "..."} : on garde ce texte. */
    private static String message(int code, String reponse) {
        if (code == 0) return reponse;
        if (code == 401) return "Identifiant ou mot de passe incorrect, ou session expirée.";
        try {
            JSONObject o = new JSONObject(reponse);
            if (o.has("detail")) return o.getString("detail");
            return o.toString().replaceAll("[\\[\\]{}\"]", " ").trim();
        } catch (Exception e) {
            return "Erreur " + code + " du serveur.";
        }
    }
}
