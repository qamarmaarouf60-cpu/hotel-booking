/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : Ui.java
 * Responsable : CHEIKH Mahmoud
 * Rôle        : petites fonctions d'affichage réutilisées (badges, cartes KPI, formats)
 */
package com.emsi.smartbooking;

import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import java.util.Locale;

public final class Ui {

    private Ui() {
    }

    /** Badge en forme de pilule : texte coloré sur fond clair de la même couleur. */
    public static void badge(TextView tv, String texte, int couleurRes, int fondRes) {
        tv.setText(texte);
        tv.setTextColor(ContextCompat.getColor(tv.getContext(), couleurRes));
        tv.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(tv.getContext(), fondRes)));
    }

    public static void badgeRisque(TextView tv, String niveau) {
        badge(tv, niveau.toUpperCase(Locale.FRANCE), Risque.couleur(niveau), Risque.fond(niveau));
    }

    public static void badgeStatut(TextView tv, String statut) {
        badge(tv, statut, Statut.couleur(statut), Statut.fond(statut));
    }

    /**
     * Remplit une carte KPI (layout vue_kpi) : icône, valeur, libellé, détail.
     * couleurRes colore l'icône et son fond.
     */
    public static void kpi(View carte, int icone, int couleurRes, int fondRes, String valeur, String libelle, String detail) {
        ImageView iv = carte.findViewById(R.id.kpiIcone);
        iv.setImageResource(icone);
        iv.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(carte.getContext(), couleurRes)));
        iv.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(carte.getContext(), fondRes)));
        ((TextView) carte.findViewById(R.id.kpiValeur)).setText(valeur);
        ((TextView) carte.findViewById(R.id.kpiLibelle)).setText(libelle);
        TextView tvDetail = carte.findViewById(R.id.kpiDetail);
        tvDetail.setText(detail);
        tvDetail.setVisibility(detail == null || detail.isEmpty() ? View.GONE : View.VISIBLE);
    }

    /** Remplit un Spinner avec le style de l'application. */
    public static void remplir(android.widget.Spinner sp, String[] valeurs) {
        android.widget.ArrayAdapter<String> a = new android.widget.ArrayAdapter<>(sp.getContext(), R.layout.item_spinner, valeurs);
        a.setDropDownViewResource(R.layout.item_spinner_liste);
        sp.setAdapter(a);
    }

    /** Ajoute une ligne « libellé | valeur » à un TableLayout (résumé, détail). */
    public static void ligne(android.widget.TableLayout table, String libelle, String valeur) {
        android.content.Context c = table.getContext();
        android.widget.TableRow tr = new android.widget.TableRow(c);
        int p = (int) (8 * c.getResources().getDisplayMetrics().density);
        TextView a = new TextView(c);
        a.setText(libelle);
        a.setTextSize(13);
        a.setTextColor(ContextCompat.getColor(c, R.color.texte_secondaire));
        a.setPadding(0, p, p, p);
        TextView b = new TextView(c);
        b.setText(valeur);
        b.setTextSize(14);
        b.setGravity(android.view.Gravity.END);
        b.setTextColor(ContextCompat.getColor(c, R.color.texte));
        b.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(c, R.font.poppins_medium));
        b.setPadding(p, p, 0, p);
        tr.addView(a);
        tr.addView(b);
        if (table.getChildCount() > 0) tr.setBackgroundResource(R.drawable.ligne_haut);
        table.addView(tr);
    }

    /** Efface le message d'erreur d'un champ dès que l'utilisateur le modifie. */
    public static void effacerErreurs(android.app.Activity a, int... idsChamps) {
        for (int id : idsChamps) {
            com.google.android.material.textfield.TextInputLayout til = a.findViewById(id);
            if (til.getEditText() == null) continue;
            til.getEditText().addTextChangedListener(new android.text.TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int st, int c, int af) {
                }

                @Override
                public void onTextChanged(CharSequence s, int st, int b, int c) {
                    til.setError(null);
                }

                @Override
                public void afterTextChanged(android.text.Editable s) {
                }
            });
        }
    }

    public static String pourcent(double v) {
        return String.format(Locale.FRANCE, "%.1f %%", v).replace(",0 %", " %");
    }

    public static final String[] MOIS_COURTS = {"J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D"};
    public static final String[] MOIS_ABREGES = {"Janv.", "Févr.", "Mars", "Avr.", "Mai", "Juin",
            "Juil.", "Août", "Sept.", "Oct.", "Nov.", "Déc."};
}
