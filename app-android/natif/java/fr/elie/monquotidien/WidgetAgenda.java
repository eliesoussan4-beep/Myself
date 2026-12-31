package fr.elie.monquotidien;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Widget « Agenda » (Bento Sauge) : chaque jour est une tuile ; sous le numéro, un rond par événement
 *  et un carré par tâche, aux couleurs des catégories (scène et boulot d'abord, puis Arsenal, puis le reste).
 *  Toucher un jour ouvre la petite fenêtre du jour (JourActivity). */
public class WidgetAgenda extends AppWidgetProvider {
    static final String PREC = "fr.elie.monquotidien.AGENDA_PREC";
    static final String SUIV = "fr.elie.monquotidien.AGENDA_SUIV";
    static final String AUJ = "fr.elie.monquotidien.AGENDA_AUJ";
    static final int TX = 0xFF18202C, DIM = 0xFF5E6878, ACC = 0xFF4F7A63;
    static final int[] CASES = {
        R.id.c0, R.id.c1, R.id.c2, R.id.c3, R.id.c4, R.id.c5, R.id.c6,
        R.id.c7, R.id.c8, R.id.c9, R.id.c10, R.id.c11, R.id.c12, R.id.c13,
        R.id.c14, R.id.c15, R.id.c16, R.id.c17, R.id.c18, R.id.c19, R.id.c20,
        R.id.c21, R.id.c22, R.id.c23, R.id.c24, R.id.c25, R.id.c26, R.id.c27,
        R.id.c28, R.id.c29, R.id.c30, R.id.c31, R.id.c32, R.id.c33, R.id.c34,
        R.id.c35, R.id.c36, R.id.c37, R.id.c38, R.id.c39, R.id.c40, R.id.c41
    };
    static final int[] NUMS = {
        R.id.n0, R.id.n1, R.id.n2, R.id.n3, R.id.n4, R.id.n5, R.id.n6,
        R.id.n7, R.id.n8, R.id.n9, R.id.n10, R.id.n11, R.id.n12, R.id.n13,
        R.id.n14, R.id.n15, R.id.n16, R.id.n17, R.id.n18, R.id.n19, R.id.n20,
        R.id.n21, R.id.n22, R.id.n23, R.id.n24, R.id.n25, R.id.n26, R.id.n27,
        R.id.n28, R.id.n29, R.id.n30, R.id.n31, R.id.n32, R.id.n33, R.id.n34,
        R.id.n35, R.id.n36, R.id.n37, R.id.n38, R.id.n39, R.id.n40, R.id.n41
    };
    static final int[][] MARQUES = {
        {R.id.m0_0, R.id.m0_1, R.id.m0_2},
        {R.id.m1_0, R.id.m1_1, R.id.m1_2},
        {R.id.m2_0, R.id.m2_1, R.id.m2_2},
        {R.id.m3_0, R.id.m3_1, R.id.m3_2},
        {R.id.m4_0, R.id.m4_1, R.id.m4_2},
        {R.id.m5_0, R.id.m5_1, R.id.m5_2},
        {R.id.m6_0, R.id.m6_1, R.id.m6_2},
        {R.id.m7_0, R.id.m7_1, R.id.m7_2},
        {R.id.m8_0, R.id.m8_1, R.id.m8_2},
        {R.id.m9_0, R.id.m9_1, R.id.m9_2},
        {R.id.m10_0, R.id.m10_1, R.id.m10_2},
        {R.id.m11_0, R.id.m11_1, R.id.m11_2},
        {R.id.m12_0, R.id.m12_1, R.id.m12_2},
        {R.id.m13_0, R.id.m13_1, R.id.m13_2},
        {R.id.m14_0, R.id.m14_1, R.id.m14_2},
        {R.id.m15_0, R.id.m15_1, R.id.m15_2},
        {R.id.m16_0, R.id.m16_1, R.id.m16_2},
        {R.id.m17_0, R.id.m17_1, R.id.m17_2},
        {R.id.m18_0, R.id.m18_1, R.id.m18_2},
        {R.id.m19_0, R.id.m19_1, R.id.m19_2},
        {R.id.m20_0, R.id.m20_1, R.id.m20_2},
        {R.id.m21_0, R.id.m21_1, R.id.m21_2},
        {R.id.m22_0, R.id.m22_1, R.id.m22_2},
        {R.id.m23_0, R.id.m23_1, R.id.m23_2},
        {R.id.m24_0, R.id.m24_1, R.id.m24_2},
        {R.id.m25_0, R.id.m25_1, R.id.m25_2},
        {R.id.m26_0, R.id.m26_1, R.id.m26_2},
        {R.id.m27_0, R.id.m27_1, R.id.m27_2},
        {R.id.m28_0, R.id.m28_1, R.id.m28_2},
        {R.id.m29_0, R.id.m29_1, R.id.m29_2},
        {R.id.m30_0, R.id.m30_1, R.id.m30_2},
        {R.id.m31_0, R.id.m31_1, R.id.m31_2},
        {R.id.m32_0, R.id.m32_1, R.id.m32_2},
        {R.id.m33_0, R.id.m33_1, R.id.m33_2},
        {R.id.m34_0, R.id.m34_1, R.id.m34_2},
        {R.id.m35_0, R.id.m35_1, R.id.m35_2},
        {R.id.m36_0, R.id.m36_1, R.id.m36_2},
        {R.id.m37_0, R.id.m37_1, R.id.m37_2},
        {R.id.m38_0, R.id.m38_1, R.id.m38_2},
        {R.id.m39_0, R.id.m39_1, R.id.m39_2},
        {R.id.m40_0, R.id.m40_1, R.id.m40_2},
        {R.id.m41_0, R.id.m41_1, R.id.m41_2}
    };
    static final int[] LIGNES = {R.id.r0, R.id.r1, R.id.r2, R.id.r3, R.id.r4, R.id.r5};

    @Override
    public void onUpdate(Context ctx, AppWidgetManager m, int[] ids) {
        for (int id : ids) dessiner(ctx, m, id);
        MajFond.planifier(ctx);
    }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        super.onReceive(ctx, intent);
        String a = intent.getAction();
        if (PREC.equals(a) || SUIV.equals(a) || AUJ.equals(a)) {
            SharedPreferences p = ctx.getSharedPreferences(WidgetPont.PREFS, Context.MODE_PRIVATE);
            int dec = AUJ.equals(a) ? 0 : p.getInt("agenda_decalage", 0) + (SUIV.equals(a) ? 1 : -1);
            p.edit().putInt("agenda_decalage", dec).apply();
            toutMettreAJour(ctx);
        }
    }

    static void toutMettreAJour(Context ctx) {
        AppWidgetManager m = AppWidgetManager.getInstance(ctx);
        for (int id : m.getAppWidgetIds(new ComponentName(ctx, WidgetAgenda.class))) dessiner(ctx, m, id);
    }

    static PendingIntent diffuser(Context ctx, String action, int code) {
        Intent i = new Intent(ctx, WidgetAgenda.class);
        i.setAction(action);
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static PendingIntent jour(Context ctx, String d, int code) {
        Intent i = new Intent(ctx, JourActivity.class);
        i.putExtra("mq_date", d);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        return PendingIntent.getActivity(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static JSONObject jours(Context ctx) {
        try {
            JSONObject o = new JSONObject(ctx.getSharedPreferences(WidgetPont.PREFS, Context.MODE_PRIVATE).getString("agenda", "{}")).optJSONObject("jours");
            return o != null ? o : new JSONObject();
        } catch (Exception e) { return new JSONObject(); }
    }

    static int couleur(String c, int defaut) {
        try { return Color.parseColor(c); } catch (Exception e) { return defaut; }
    }

    static void dessiner(Context ctx, AppWidgetManager m, int id) {
        SharedPreferences p = ctx.getSharedPreferences(WidgetPont.PREFS, Context.MODE_PRIVATE);
        int dec = p.getInt("agenda_decalage", 0);
        JSONObject jours = jours(ctx);

        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_agenda);
        Calendar auj = Calendar.getInstance();
        Calendar c = Calendar.getInstance();
        c.set(Calendar.DAY_OF_MONTH, 1);
        c.add(Calendar.MONTH, dec);
        int an = c.get(Calendar.YEAR), mois = c.get(Calendar.MONTH);
        int debut = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7;   // lundi = 0
        int nb = c.getActualMaximum(Calendar.DAY_OF_MONTH);
        String titre = new SimpleDateFormat("LLLL yyyy", Locale.FRENCH).format(c.getTime());
        if (titre.length() > 0) titre = titre.substring(0, 1).toUpperCase(Locale.FRENCH) + titre.substring(1);
        v.setTextViewText(R.id.wa_titre, titre);
        v.setOnClickPendingIntent(R.id.wa_prec, diffuser(ctx, PREC, 8001));
        v.setOnClickPendingIntent(R.id.wa_suiv, diffuser(ctx, SUIV, 8002));
        v.setOnClickPendingIntent(R.id.wa_titre, diffuser(ctx, AUJ, 8003));

        int lignes = (debut + nb + 6) / 7;
        for (int r = 0; r < 6; r++) v.setViewVisibility(LIGNES[r], r < lignes ? View.VISIBLE : View.GONE);
        for (int k = 0; k < 42; k++) {
            int jourN = k - debut + 1, idc = CASES[k], idn = NUMS[k];
            if (jourN < 1 || jourN > nb) {
                v.setTextViewText(idn, "");
                v.setInt(idc, "setBackgroundResource", 0);
                for (int j = 0; j < 3; j++) v.setViewVisibility(MARQUES[k][j], View.GONE);
                continue;
            }
            String d = String.format(Locale.ROOT, "%04d-%02d-%02d", an, mois + 1, jourN);
            boolean estAuj = an == auj.get(Calendar.YEAR) && mois == auj.get(Calendar.MONTH) && jourN == auj.get(Calendar.DAY_OF_MONTH);
            boolean we = (k % 7) >= 5;
            SpannableStringBuilder t = new SpannableStringBuilder(String.valueOf(jourN));
            if (estAuj) t.setSpan(new StyleSpan(Typeface.BOLD), 0, t.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            v.setTextViewText(idn, t);
            v.setTextColor(idn, estAuj ? ACC : we ? DIM : TX);
            // jusqu'à 3 vraies formes (taille fixe) : rond = événement, carré = tâche, à la couleur de la catégorie
            JSONArray l = jours.optJSONArray(d);
            int mis = 0;
            for (int i = 0; l != null && i < l.length() && mis < 3; i++) {   // la page les envoie déjà triés (priorité, heure)
                JSONObject x = l.optJSONObject(i);
                if (x == null || x.optInt("f", 0) == 1) continue;
                int im = MARQUES[k][mis];
                v.setImageViewResource(im, x.optInt("e", 0) == 1 ? R.drawable.w_rond : R.drawable.w_carre);
                v.setInt(im, "setColorFilter", couleur(x.optString("c"), DIM));
                v.setViewVisibility(im, View.VISIBLE);
                mis++;
            }
            if (l == null && jours.optInt(d, 0) > 0 && mis == 0) {   // ancien format (avant la mise à jour de la page) : un rond gris
                v.setImageViewResource(MARQUES[k][0], R.drawable.w_rond);
                v.setInt(MARQUES[k][0], "setColorFilter", DIM);
                v.setViewVisibility(MARQUES[k][0], View.VISIBLE);
                mis = 1;
            }
            for (int j = mis; j < 3; j++) v.setViewVisibility(MARQUES[k][j], View.GONE);
            v.setInt(idc, "setBackgroundResource", estAuj ? R.drawable.w_auj : R.drawable.w_tuile);
            v.setOnClickPendingIntent(idc, jour(ctx, d, 7000 + k));
        }
        m.updateAppWidget(id, v);
    }
}
