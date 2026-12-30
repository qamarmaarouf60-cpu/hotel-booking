/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : Risque.java
 * Responsable : MAAROUF Qamar
 * Rôle        : niveaux de risque (seuils modifiables ici), couleurs et recommandations
 */
package com.emsi.smartbooking;

public final class Risque {

    // Seuils : Faible < 30 %, Moyen de 30 % à moins de 70 %, Élevé >= 70 % (comme Django)
    public static double SEUIL_MOYEN = 0.30;
    public static double SEUIL_ELEVE = 0.70;

    public static final String FAIBLE = "Faible";
    public static final String MOYEN = "Moyen";
    public static final String ELEVE = "Élevé";
    public static final String AUCUN = "Non prédit";

    public static final String[] NIVEAUX = {FAIBLE, MOYEN, ELEVE};

    private Risque() {
    }

    /** probabilite = -1 : pas encore de prédiction pour cette réservation. */
    public static String niveau(double probabilite) {
        if (probabilite < 0) return AUCUN;
        if (probabilite >= SEUIL_ELEVE) return ELEVE;
        if (probabilite >= SEUIL_MOYEN) return MOYEN;
        return FAIBLE;
    }

    /** Texte du badge, ex. « RISQUE ÉLEVÉ ». */
    public static String badge(String niveau) {
        if (AUCUN.equals(niveau)) return "NON PRÉDIT";
        return "RISQUE " + niveau.toUpperCase(java.util.Locale.FRANCE);
    }

    public static int couleur(String niveau) {
        if (ELEVE.equals(niveau)) return R.color.danger;
        if (MOYEN.equals(niveau)) return R.color.alerte;
        if (AUCUN.equals(niveau)) return R.color.texte_discret;
        return R.color.succes;
    }

    public static int fond(String niveau) {
        if (ELEVE.equals(niveau)) return R.color.danger_fond;
        if (MOYEN.equals(niveau)) return R.color.alerte_fond;
        if (AUCUN.equals(niveau)) return R.color.grille;
        return R.color.succes_fond;
    }

    public static String recommandation(String niveau) {
        if (AUCUN.equals(niveau)) {
            return "Aucune prédiction pour cette réservation : lancez une prédiction.";
        }
        if (ELEVE.equals(niveau)) {
            return "Cette réservation présente une forte probabilité d'annulation. "
                    + "Contactez le client pour confirmer la réservation.";
        }
        if (MOYEN.equals(niveau)) {
            return "Cette réservation présente un risque d'annulation modéré. "
                    + "Un suivi préventif est recommandé.";
        }
        return "Cette réservation présente un faible risque d'annulation. "
                + "Aucune intervention particulière n'est nécessaire.";
    }
}
