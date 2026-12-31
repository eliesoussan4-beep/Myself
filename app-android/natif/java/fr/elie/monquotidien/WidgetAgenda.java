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
            int jourN = k - debut + 1, idc = CASES[k];
            if (jourN < 1 || jourN > nb) {
                v.setTextViewText(idc, "");
                v.setInt(idc, "setBackgroundResource", 0);
                continue;
            }
            String d = String.format(Locale.ROOT, "%04d-%02d-%02d", an, mois + 1, jourN);
            boolean estAuj = an == auj.get(Calendar.YEAR) && mois == auj.get(Calendar.MONTH) && jourN == auj.get(Calendar.DAY_OF_MONTH);
            boolean we = (k % 7) >= 5;
            SpannableStringBuilder t = new SpannableStringBuilder(String.valueOf(jourN));
            if (estAuj) t.setSpan(new StyleSpan(Typeface.BOLD), 0, t.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            t.append("\n");
            int s0 = t.length();
            JSONArray l = jours.optJSONArray(d);
            int mis = 0;
            for (int i = 0; l != null && i < l.length() && mis < 3; i++) {   // la page les envoie déjà triés (priorité, heure)
                JSONObject x = l.optJSONObject(i);
                if (x == null || x.optInt("f", 0) == 1) continue;
                if (mis > 0) { int e0 = t.length(); t.append("\u2009"); t.setSpan(new RelativeSizeSpan(0.6f), e0, e0 + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE); }   // petit espace entre deux marques
                int a = t.length();
                boolean ev = x.optInt("e", 0) == 1;
                t.append(ev ? "●" : "■");
                t.setSpan(new ForegroundColorSpan(couleur(x.optString("c"), DIM)), a, a + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                t.setSpan(new RelativeSizeSpan(ev ? 1.25f : 1.0f), a, a + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);   // assez gros pour se voir d'un coup d'œil
                mis++;
            }
            if (l == null && jours.optInt(d, 0) > 0) {   // ancien format (avant la mise à jour de la page) : un point gris
                int a = t.length(); t.append("●");
                t.setSpan(new ForegroundColorSpan(DIM), a, a + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                t.setSpan(new RelativeSizeSpan(1.25f), a, a + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
            if (t.length() == s0) t.append(" ");
            v.setTextViewText(idc, t);
            v.setTextColor(idc, estAuj ? ACC : we ? DIM : TX);
            v.setInt(idc, "setBackgroundResource", estAuj ? R.drawable.w_auj : R.drawable.w_tuile);
            v.setOnClickPendingIntent(idc, jour(ctx, d, 7000 + k));
        }
        m.updateAppWidget(id, v);
    }
}
