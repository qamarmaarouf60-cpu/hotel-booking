/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : ui/AnneauView.java
 * Responsable : MAAROUF Qamar
 * Rôle        : indicateur circulaire de la probabilité d'annulation (avec animation)
 */
package com.emsi.smartbooking.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.emsi.smartbooking.R;

public class AnneauView extends View {

    private float valeur;           // 0..1 affiché
    private int couleur;
    private final Paint pFond = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pArc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pTexte = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pSous = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private String sousTitre = "d'annulation";

    public AnneauView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        couleur = ContextCompat.getColor(context, R.color.or);
        pFond.setStyle(Paint.Style.STROKE);
        pFond.setColor(ContextCompat.getColor(context, R.color.grille));
        pArc.setStyle(Paint.Style.STROKE);
        pArc.setStrokeCap(Paint.Cap.ROUND);
        pTexte.setTextAlign(Paint.Align.CENTER);
        pTexte.setColor(ContextCompat.getColor(context, R.color.navy));
        Typeface poppins = ResourcesCompat.getFont(context, R.font.poppins_semibold);
        if (poppins != null) pTexte.setTypeface(poppins);
        pSous.setTextAlign(Paint.Align.CENTER);
        pSous.setColor(ContextCompat.getColor(context, R.color.texte_secondaire));
    }

    public void setSousTitre(String s) {
        sousTitre = s;
        invalidate();
    }

    /** probabilite entre 0 et 1, couleur = ressource couleur du niveau de risque. */
    public void setValeur(double probabilite, int couleurRes, boolean animer) {
        couleur = ContextCompat.getColor(getContext(), couleurRes);
        setContentDescription(Math.round(probabilite * 100) + " % " + sousTitre);
        if (!animer) {
            valeur = (float) probabilite;
            invalidate();
            return;
        }
        ValueAnimator a = ValueAnimator.ofFloat(0, (float) probabilite);
        a.setDuration(900);
        a.setInterpolator(new DecelerateInterpolator());
        a.addUpdateListener(an -> {
            valeur = (float) an.getAnimatedValue();
            invalidate();
        });
        a.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float taille = Math.min(getWidth(), getHeight() - getPaddingBottom());
        float epaisseur = taille * 0.085f;
        pFond.setStrokeWidth(epaisseur);
        pArc.setStrokeWidth(epaisseur);
        pArc.setColor(couleur);
        float m = epaisseur / 2 + dp;
        float cx = getWidth() / 2f, cy = (getHeight() - getPaddingBottom()) / 2f;
        RectF r = new RectF(cx - taille / 2 + m, cy - taille / 2 + m, cx + taille / 2 - m, cy + taille / 2 - m);
        canvas.drawArc(r, 0, 360, false, pFond);
        canvas.drawArc(r, -90, 360 * valeur, false, pArc);

        pTexte.setTextSize(taille * 0.24f);
        canvas.drawText(Math.round(valeur * 100) + "%", cx, cy + taille * 0.06f, pTexte);
        pSous.setTextSize(taille * 0.075f);
        canvas.drawText(sousTitre, cx, cy + taille * 0.2f, pSous);
    }
}
