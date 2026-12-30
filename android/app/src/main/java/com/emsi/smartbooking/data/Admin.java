/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : data/Admin.java
 * Responsable : CHEIKH Mahmoud
 * Rôle        : un compte administrateur (le mot de passe n'est jamais gardé en clair)
 */
package com.emsi.smartbooking.data;

public class Admin {
    public static final String[] ROLES = {"Administrateur", "Gestionnaire", "Réceptionniste"};
    public static final String[] HOTELS = {"Tous les hôtels", "City Hotel", "Resort Hotel"};

    public long id;
    public String identifiant;
    public String email;
    public String nomComplet;
    public String role;
    public int hotel;          // 0 = tous, 1 = City, 2 = Resort
    public String creeLe;

    public String prenom() {
        String n = nomComplet == null ? "" : nomComplet.trim();
        int espace = n.indexOf(' ');
        return espace > 0 ? n.substring(0, espace) : n;
    }

    public String initiales() {
        String[] mots = (nomComplet == null ? "?" : nomComplet.trim()).split("\\s+");
        String i = mots[0].isEmpty() ? "?" : mots[0].substring(0, 1);
        if (mots.length > 1 && !mots[mots.length - 1].isEmpty()) i += mots[mots.length - 1].substring(0, 1);
        return i.toUpperCase(java.util.Locale.FRANCE);
    }
}
