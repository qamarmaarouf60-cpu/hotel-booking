/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : Statut.java
 * Responsable : MOUNTASSIR Ikram
 * Rôle        : statuts d'une réservation, leur code Django et leurs couleurs
 */
package com.emsi.smartbooking;

public final class Statut {

    public static final String EN_ATTENTE = "En attente";
    public static final String CONFIRMEE = "Confirmée";
    public static final String ANNULEE = "Annulée";
    public static final String TERMINEE = "Terminée";

    public static final String[] TOUS = {EN_ATTENTE, CONFIRMEE, ANNULEE, TERMINEE};
    /** Les mêmes statuts, comme Django les écrit (même ordre). */
    public static final String[] CODES = {"pending", "confirmed", "canceled", "completed"};

    private Statut() {
    }

    public static String depuisCode(String code) {
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(code)) return TOUS[i];
        return EN_ATTENTE;
    }

    public static String code(String statut) {
        for (int i = 0; i < TOUS.length; i++) if (TOUS[i].equals(statut)) return CODES[i];
        return CODES[0];
    }

    public static int couleur(String statut) {
        if (CONFIRMEE.equals(statut)) return R.color.succes;
        if (ANNULEE.equals(statut)) return R.color.danger;
        if (TERMINEE.equals(statut)) return R.color.navy_secondaire;
        return R.color.info;
    }

    public static int fond(String statut) {
        if (CONFIRMEE.equals(statut)) return R.color.succes_fond;
        if (ANNULEE.equals(statut)) return R.color.danger_fond;
        if (TERMINEE.equals(statut)) return R.color.grille;
        return R.color.info_fond;
    }
}
