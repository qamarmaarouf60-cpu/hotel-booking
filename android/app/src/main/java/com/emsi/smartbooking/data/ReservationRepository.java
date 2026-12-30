/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : data/ReservationRepository.java
 * Responsable : MOUNTASSIR Ikram
 * Rôle        : charge les réservations depuis Django, les garde en mémoire et les filtre
 */
package com.emsi.smartbooking.data;

import com.emsi.smartbooking.Reservation;
import com.emsi.smartbooking.Statut;

import org.json.JSONArray;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Locale;

public class ReservationRepository {

    public static final int TOUTES_DATES = 0, AUJOURDHUI = 1, CETTE_SEMAINE = 2, CE_MOIS = 3, DATE_PRECISE = 4;

    /** Dernière liste reçue de Django (partagée par les écrans). */
    private static final ArrayList<Reservation> LISTE = new ArrayList<>();

    public ReservationRepository() {
    }

    public ReservationRepository(android.content.Context contexte) {
    }

    /** Remplace la liste par la réponse de GET reservations/, triée par date d'arrivée. */
    public static void remplir(JSONArray json) {
        LISTE.clear();
        for (int i = 0; i < json.length(); i++) {
            LISTE.add(Reservation.depuisJson(json.optJSONObject(i)));
        }
        Collections.sort(LISTE, (a, b) -> a.dateIso.compareTo(b.dateIso));
    }

    public ArrayList<Reservation> toutes() {
        return new ArrayList<>(LISTE);
    }

    /** Réservations d'un hôtel (0 = tous, 1 = City, 2 = Resort). */
    public ArrayList<Reservation> parHotel(int hotel) {
        ArrayList<Reservation> l = new ArrayList<>();
        for (Reservation r : LISTE) if (hotel == 0 || r.hotel == hotel - 1) l.add(r);
        return l;
    }

    /**
     * Recherche + filtres. texte : numéro, hôtel ou nom du client ; niveau / statut : null = tous ;
     * periode : une des constantes ci-dessus ; dateIso : utilisée seulement pour DATE_PRECISE.
     */
    public ArrayList<Reservation> filtrer(String texte, int hotel, String niveau, String statut,
                                          int periode, String dateIso) {
        ArrayList<Reservation> resultat = new ArrayList<>();
        String t = texte == null ? "" : texte.trim().toLowerCase(Locale.FRANCE);
        Calendar aujourdhui = Calendar.getInstance();
        String jour = iso(aujourdhui);
        Calendar finSemaine = (Calendar) aujourdhui.clone();
        finSemaine.add(Calendar.DAY_OF_MONTH, 6);
        String fin = iso(finSemaine);
        String moisCourant = jour.substring(0, 7);
        for (Reservation r : parHotel(hotel)) {
            if (niveau != null && !niveau.equals(r.niveau())) continue;
            if (statut != null && !statut.equals(r.statut)) continue;
            String d = r.dateIso;
            if (periode == AUJOURDHUI && !d.equals(jour)) continue;
            if (periode == CETTE_SEMAINE && (d.compareTo(jour) < 0 || d.compareTo(fin) > 0)) continue;
            if (periode == CE_MOIS && !d.startsWith(moisCourant)) continue;
            if (periode == DATE_PRECISE && !d.equals(dateIso)) continue;
            if (!t.isEmpty()) {
                String cible = (r.numero() + " " + r.id + " " + r.hotelCourt() + " "
                        + r.nomClient).toLowerCase(Locale.FRANCE);
                if (!cible.contains(t)) continue;
            }
            resultat.add(r);
        }
        return resultat;
    }

    public Reservation trouver(int id) {
        for (Reservation r : LISTE) if (r.id == id) return r;
        return null;
    }

    public static String iso(Calendar c) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.FRANCE).format(c.getTime());
    }

    /** Petits compteurs utiles au tableau de bord. */
    public static int compter(ArrayList<Reservation> l, String statut) {
        int n = 0;
        for (Reservation r : l) if (statut.equals(r.statut)) n++;
        return n;
    }

    public static int compterNiveau(ArrayList<Reservation> l, String niveau) {
        int n = 0;
        for (Reservation r : l) if (niveau.equals(r.niveau())) n++;
        return n;
    }

    public static final String[] STATUTS = Statut.TOUS;
}
