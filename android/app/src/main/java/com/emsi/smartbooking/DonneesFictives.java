/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : DonneesFictives.java
 * Responsable : MOUNTASSIR Ikram
 * Rôle        : réservations de démonstration (pour remplir la base au premier lancement)
 *               et statistiques mensuelles réelles du dataset
 */
package com.emsi.smartbooking;

import java.util.ArrayList;

public class DonneesFictives {

    public static final String[] NOMS_MOIS = {"Janvier", "Février", "Mars", "Avril", "Mai", "Juin",
            "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre"};

    /**
     * Statistiques mensuelles RÉELLES de notre dataset intégré (réservations + météo).
     * STATS[hôtel][année][mois] = "réservations,annulations,température moyenne,% de jours de pluie"
     * hôtel : 0 = City Hotel (météo de Lisbonne), 1 = Resort Hotel (météo de Faro)
     * année : 0 = 2015, 1 = 2016, 2 = 2017 ; "0,0,0,0" = pas de données ce mois-là.
     */
    public static final String[] ANNEES = {"2015", "2016", "2017"};
    public static final String[][][] STATS = {
        { // City Hotel
            { // 2015
                "0,0,0,0", "0,0,0,0", "0,0,0,0", "0,0,0,0", "0,0,0,0", "0,0,0,0", "1398,939,21.5,0", "2480,1232,21.7,3", "3529,1543,19.9,7", "3386,1321,18.4,45", "1235,301,15.6,10", "1654,668,14.1,16"
            },
            { // 2016
                "1364,438,13.4,48", "2371,930,12.1,34", "3046,1108,12.0,23", "3561,1539,14.0,40", "3676,1436,16.3,39", "3923,1720,20.1,3", "3131,1043,22.9,6", "3378,1247,23.3,0", "3871,1567,21.6,3", "4219,1947,18.5,29", "3122,1360,14.7,40", "2478,1072,12.6,19"
            },
            { // 2017
                "2372,1044,10.6,23", "2594,971,12.6,36", "3412,1278,13.6,26", "3919,1926,17.2,3", "4556,2217,18.7,23", "3971,1808,21.8,0", "3559,1324,21.9,6", "3125,1123,22.4,3", "0,0,0,0", "0,0,0,0", "0,0,0,0", "0,0,0,0"
            },
        },
        { // Resort Hotel
            { // 2015
                "0,0,0,0", "0,0,0,0", "0,0,0,0", "0,0,0,0", "0,0,0,0", "0,0,0,0", "1378,320,25.2,0", "1409,366,23.4,0", "1585,551,21.1,3", "1571,411,19.4,45", "1105,185,16.7,10", "1266,305,16.0,16"
            },
            { // 2016
                "884,119,14.6,35", "1520,407,13.6,17", "1778,369,13.4,6", "1867,522,15.6,23", "1802,479,17.8,32", "1369,376,21.9,0", "1441,456,24.9,0", "1685,578,25.3,0", "1523,455,23.4,3", "1984,567,19.8,19", "1332,276,16.0,27", "1382,326,14.7,26"
            },
            { // 2017
                "1309,206,11.5,16", "1583,388,13.4,29", "1558,394,14.4,35", "1742,537,17.2,10", "1757,545,19.6,16", "1676,631,24.2,0", "1754,660,24.9,0", "1800,693,25.6,6", "0,0,0,0", "0,0,0,0", "0,0,0,0", "0,0,0,0"
            },
        }
    };

    /**
     * Chiffres d'un mois : {réservations, annulations, température x10, % jours de pluie}.
     * hotel : 0 = tous, 1 = City, 2 = Resort. Pour « tous », on additionne et on fait la moyenne de la météo.
     */
    public static int[] mois(int hotel, int annee, int mois) {
        int[] total = new int[4];
        int nbHotels = 0;
        for (int h = 0; h < 2; h++) {
            if (hotel != 0 && hotel - 1 != h) continue;
            String[] v = STATS[h][annee][mois].split(",");
            total[0] += Integer.parseInt(v[0]);
            total[1] += Integer.parseInt(v[1]);
            total[2] += (int) Math.round(Double.parseDouble(v[2]) * 10);
            total[3] += Integer.parseInt(v[3]);
            nbHotels++;
        }
        if (nbHotels > 1) {
            total[2] /= nbHotels;
            total[3] /= nbHotels;
        }
        return total;
    }
}
