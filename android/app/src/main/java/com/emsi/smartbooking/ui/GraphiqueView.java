/*
 * Projet      : Smart-Booking (Groupe 9)
 * Fichier     : ui/GraphiqueView.java
 * Responsable : MAAROUF Qamar
 * Rôle        : graphique dessiné à la main (courbe ou barres), sans bibliothèque externe.
 *               Toucher un point affiche sa valeur (info-bulle).
 */
package com.emsi.smartbooking.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.emsi.smartbooking.R;

import java.util.Locale;

public class GraphiqueView extends View {

    private float[] valeurs = new float[0];
    private String[] etiquettes = new String[0];
    private boolean barres;
    private String suffixe = "";
    private int selection = -1;

    private final Paint pLigne = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pAire = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pPoint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pGrille = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pTexte = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pBarre = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pBulle = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pBulleTexte = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private final int or, navy, navyClair, gris;

    public GraphiqueView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        or = ContextCompat.getColor(context, R.color.or);
        navy = ContextCompat.getColor(context, R.color.navy);
        navyClair = ContextCompat.getColor(context, R.color.navy_secondaire);
        gris = ContextCompat.getColor(context, R.color.texte_secondaire);

        pLigne.setStyle(Paint.Style.STROKE);
        pLigne.setStrokeWidth(2.5f * dp);
        pLigne.setStrokeCap(Paint.Cap.ROUND);
        pLigne.setColor(or);
        pPoint.setColor(or);
        pGrille.setColor(ContextCompat.getColor(context, R.color.grille));
        pGrille.setStrokeWidth(dp);
        pTexte.setColor(gris);
        pTexte.setTextSize(10.5f * dp);
        pBulle.setColor(navy);
        pBulleTexte.setColor(ContextCompat.getColor(context, R.color.blanc));
        pBulleTexte.setTextSize(12 * dp);
        Typeface poppins = ResourcesCompat.getFont(context, R.font.poppins_semibold);
        if (poppins != null) pBulleTexte.setTypeface(poppins);
        pBulleTexte.setTextAlign(Paint.Align.CENTER);
    }

    /** barres = true : histogramme bleu nuit (le maximum en or) ; false : courbe dorée. */
    public void setDonnees(float[] valeurs, String[] etiquettes, boolean barres, String suffixe) {
        this.valeurs = valeurs;
        this.etiquettes = etiquettes;
        this.barres = barres;
        this.suffixe = suffixe;
        this.selection = -1;
        setContentDescription(description());
        invalidate();
    }

    private String description() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < valeurs.length; i++) sb.append(etiquettes[i]).append(' ').append(format(valeurs[i])).append(", ");
        return sb.toString();
    }

    private String format(float v) {
        return (v == Math.round(v) ? String.valueOf(Math.round(v)) : String.format(Locale.FRANCE, "%.1f", v)) + suffixe;
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        int h = MeasureSpec.getMode(hSpec) == MeasureSpec.EXACTLY ? MeasureSpec.getSize(hSpec) : (int) (200 * dp);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (valeurs.length == 0) return;
        float gauche = 34 * dp, droite = getWidth() - 8 * dp, haut = 34 * dp, bas = getHeight() - 22 * dp;
        float max = 0;
        for (float v : valeurs) max = Math.max(max, v);
        if (max <= 0) max = 1;
        max = arrondiHaut(max);

        // Grille horizontale + valeurs de l'axe
        pTexte.setTextAlign(Paint.Align.RIGHT);
        for (int i = 0; i <= 4; i++) {
            float y = bas - (bas - haut) * i / 4f;
            canvas.drawLine(gauche, y, droite, y, pGrille);
            canvas.drawText(compact(max * i / 4f), gauche - 6 * dp, y + 4 * dp, pTexte);
        }

        int n = valeurs.length;
        float pas = (droite - gauche) / n;
        pTexte.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < n; i++) {
            canvas.drawText(etiquettes[i], gauche + pas * (i + 0.5f), getHeight() - 6 * dp, pTexte);
        }

        if (barres) {
            int iMax = 0;
            for (int i = 1; i < n; i++) if (valeurs[i] > valeurs[iMax]) iMax = i;
            for (int i = 0; i < n; i++) {
                float x = gauche + pas * (i + 0.5f);
                float y = bas - (bas - haut) * valeurs[i] / max;
                pBarre.setColor(i == iMax || i == selection ? or : (i % 2 == 0 ? navy : navyClair));
                float l = Math.min(pas * 0.56f, 18 * dp);
                canvas.drawRoundRect(new RectF(x - l / 2, y, x + l / 2, bas), 5 * dp, 5 * dp, pBarre);
            }
        } else {
            Path ligne = new Path();
            Path aire = new Path();
            float px = 0, py = 0;
            boolean premier = true;
            float premierX = 0;
            for (int i = 0; i < n; i++) {
                if (valeurs[i] <= 0) continue;     // mois sans données
                float x = gauche + pas * (i + 0.5f);
                float y = bas - (bas - haut) * valeurs[i] / max;
                if (premier) {
                    ligne.moveTo(x, y);
                    aire.moveTo(x, bas);
                    aire.lineTo(x, y);
                    premierX = x;
                    premier = false;
                } else {
                    float cx = (px + x) / 2;      // courbe lissée
                    ligne.cubicTo(cx, py, cx, y, x, y);
                    aire.cubicTo(cx, py, cx, y, x, y);
                }
                px = x;
                py = y;
            }
            if (!premier) {
                aire.lineTo(px, bas);
                aire.lineTo(premierX, bas);
                aire.close();
                pAire.setShader(new LinearGradient(0, haut, 0, bas, 0x40C6A15B, 0x00C6A15B, Shader.TileMode.CLAMP));
                canvas.drawPath(aire, pAire);
                canvas.drawPath(ligne, pLigne);
                for (int i = 0; i < n; i++) {
                    if (valeurs[i] <= 0) continue;
                    float x = gauche + pas * (i + 0.5f);
                    float y = bas - (bas - haut) * valeurs[i] / max;
                    pPoint.setColor(ContextCompat.getColor(getContext(), R.color.blanc));
                    canvas.drawCircle(x, y, (i == selection ? 6 : 4.5f) * dp, pPoint);
                    pPoint.setColor(or);
                    canvas.drawCircle(x, y, (i == selection ? 4.5f : 3) * dp, pPoint);
                }
            }
        }

        // Info-bulle du point touché
        if (selection >= 0 && selection < n) {
            float x = gauche + pas * (selection + 0.5f);
            float y = bas - (bas - haut) * valeurs[selection] / max;
            String t = etiquettes[selection] + " : " + format(valeurs[selection]);
            float lt = pBulleTexte.measureText(t) + 20 * dp;
            float bx = Math.max(lt / 2, Math.min(getWidth() - lt / 2, x));
            float by = Math.max(14 * dp, y - 14 * dp);
            canvas.drawRoundRect(new RectF(bx - lt / 2, by - 24 * dp, bx + lt / 2, by), 8 * dp, 8 * dp, pBulle);
            canvas.drawText(t, bx, by - 8 * dp, pBulleTexte);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (valeurs.length == 0) return false;
        if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
            float gauche = 34 * dp, droite = getWidth() - 8 * dp;
            int i = (int) ((e.getX() - gauche) / ((droite - gauche) / valeurs.length));
            i = Math.max(0, Math.min(valeurs.length - 1, i));
            if (valeurs[i] > 0 && i != selection) {
                selection = i;
                invalidate();
            }
            getParent().requestDisallowInterceptTouchEvent(true);
            return true;
        }
        if (e.getAction() == MotionEvent.ACTION_UP) performClick();
        return super.onTouchEvent(e);
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private static float arrondiHaut(float v) {
        double p = Math.pow(10, Math.floor(Math.log10(v)));
        double[] pas = {1, 2, 4, 6, 8, 10};
        for (double s : pas) if (v <= s * p) return (float) (s * p);
        return (float) (10 * p);
    }

    private String compact(float v) {
        if (v >= 1000) return String.format(Locale.FRANCE, "%.1fk", v / 1000).replace(",0k", "k");
        return String.valueOf(Math.round(v)) + (suffixe.equals(" %") ? "%" : "");
    }
}
