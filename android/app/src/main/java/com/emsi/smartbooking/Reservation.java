/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : Reservation.java
 * Responsable : MOUNTASSIR Ikram
 * Rôle        : une réservation telle que Django l'envoie (JSON) et ce que l'écran en affiche
 */
package com.emsi.smartbooking;

import org.json.JSONObject;

import java.util.Calendar;
import java.util.Locale;

public class Reservation {

    public static final String[] DEPOTS = {"Sans dépôt", "Non remboursable", "Remboursable"};
    public static final String[] CODES_DEPOT = {"No Deposit", "Non Refund", "Refundable"};

    /** Clé de l'extra : putExtra("booking_id", id). */
    public static final String EXTRA_ID = "booking_id";

    public int id;
    public String nomClient;
    public String nomHotel;
    public int hotel;              // 0 = City Hotel (Lisbonne), 1 = Resort Hotel (Faro)
    public String chambre, typeChambre;
    public String dateArrivee;     // "jj/mm/aaaa"
    public String dateIso;         // "aaaa-mm-jj"
    public int delai;              // jours entre la réservation et l'arrivée
    public int nuitsWeekend, nuitsSemaine, adultes, enfants, bebes;
    public double prixTotal, prix; // prix total et prix moyen d'une nuit
    public int depot;
    public boolean parking;
    public String demandes = "";
    public double probabilite = -1; // dernière prédiction du Gradient Boosting (-1 = pas encore calculée)
    public String statut = Statut.EN_ATTENTE;
    public String dateCreation = "";

    /** Lit une réservation dans le JSON de Django. */
    public static Reservation depuisJson(JSONObject o) {
        Reservation r = new Reservation();
        r.id = o.optInt("id");
        r.nomClient = o.optString("username");
        r.nomHotel = o.optString("hotel_name");
        r.hotel = r.nomHotel.toLowerCase(Locale.FRANCE).contains("faro") ? 1 : 0;
        r.chambre = o.optString("room_number");
        r.typeChambre = o.optString("room_type");
        r.dateIso = o.optString("arrival_date");
        r.dateArrivee = jjmmaaaa(r.dateIso);
        r.adultes = o.optInt("adults");
        r.enfants = o.optInt("children");
        r.bebes = o.optInt("babies");
        r.parking = o.optBoolean("parking_required");
        r.demandes = o.optString("special_requests");
        r.statut = Statut.depuisCode(o.optString("status"));
        r.prixTotal = o.optDouble("total_price", 0);
        int nuits = Math.max(1, o.optInt("number_of_nights", 1));
        r.prix = r.prixTotal / nuits;
        for (int i = 0; i < CODES_DEPOT.length; i++) {
            if (CODES_DEPOT[i].equals(o.optString("deposit_type"))) r.depot = i;
        }
        // Nuits de semaine et de week-end (samedi et dimanche), comme dans le dataset
        Calendar jour = calendrier(r.dateIso);
        for (int n = 0; n < nuits; n++) {
            int j = jour.get(Calendar.DAY_OF_WEEK);
            if (j == Calendar.SATURDAY || j == Calendar.SUNDAY) r.nuitsWeekend++;
            else r.nuitsSemaine++;
            jour.add(Calendar.DAY_OF_MONTH, 1);
        }
        r.dateCreation = o.optString("created_at").length() >= 10 ? o.optString("created_at").substring(0, 10) : "";
        r.delai = (int) Math.max(0, Math.round((calendrier(r.dateIso).getTimeInMillis()
                - calendrier(r.dateCreation).getTimeInMillis()) / 86400000.0));
        if (!o.isNull("probability_percentage") && o.has("probability_percentage")) {
            r.probabilite = o.optDouble("probability_percentage") / 100.0;
        }
        return r;
    }

    /** Faible, Moyen, Élevé, ou « Non prédit ». */
    public String niveau() {
        return Risque.niveau(probabilite);
    }

    public String numero() {
        return String.format(Locale.FRANCE, "#B%05d", id);
    }

    public String hotelCourt() {
        return nomHotel == null || nomHotel.isEmpty() ? (hotel == 0 ? "City Hotel" : "Resort Hotel") : nomHotel;
    }

    public String voyageurs() {
        String t = adultes + (adultes > 1 ? " adultes" : " adulte");
        if (enfants > 0) t += ", " + enfants + (enfants > 1 ? " enfants" : " enfant");
        if (bebes > 0) t += ", " + bebes + (bebes > 1 ? " bébés" : " bébé");
        return t;
    }

    public int pourcentage() {
        return probabilite < 0 ? 0 : (int) Math.round(probabilite * 100);
    }

    public int nuits() {
        return nuitsWeekend + nuitsSemaine;
    }

    /** "2027-02-16" -> "16/02/2027" */
    public static String jjmmaaaa(String iso) {
        if (iso == null || iso.length() < 10) return "";
        return iso.substring(8, 10) + "/" + iso.substring(5, 7) + "/" + iso.substring(0, 4);
    }

    static Calendar calendrier(String iso) {
        Calendar c = Calendar.getInstance();
        if (iso != null && iso.length() >= 10) {
            c.set(Integer.parseInt(iso.substring(0, 4)), Integer.parseInt(iso.substring(5, 7)) - 1,
                    Integer.parseInt(iso.substring(8, 10)), 12, 0, 0);
        }
        return c;
    }
}
