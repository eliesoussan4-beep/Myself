package fr.elie.monquotidien;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.View;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import org.json.JSONObject;

/** Widget « Agenda » : le mois, un point par chose prévue, toucher un jour = ajouter quelque chose ce jour-là. */
public class WidgetAgenda extends AppWidgetProvider {
    static final String PREC = "fr.elie.monquotidien.AGENDA_PREC";
    static final String SUIV = "fr.elie.monquotidien.AGENDA_SUIV";
    static final String AUJ = "fr.elie.monquotidien.AGENDA_AUJ";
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

    static void dessiner(Context ctx, AppWidgetManager m, int id) {
        SharedPreferences p = ctx.getSharedPreferences(WidgetPont.PREFS, Context.MODE_PRIVATE);
        int dec = p.getInt("agenda_decalage", 0);
        JSONObject jours = new JSONObject();
        try { jours = new JSONObject(p.getString("agenda", "{}")).optJSONObject("jours"); if (jours == null) jours = new JSONObject(); } catch (Exception e) { /* rien encore */ }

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
            int jour = k - debut + 1, idc = CASES[k];
            if (jour < 1 || jour > nb) {
                v.setTextViewText(idc, "");
                v.setInt(idc, "setBackgroundResource", 0);
                continue;
            }
            String d = String.format(Locale.ROOT, "%04d-%02d-%02d", an, mois + 1, jour);
            boolean estAuj = an == auj.get(Calendar.YEAR) && mois == auj.get(Calendar.MONTH) && jour == auj.get(Calendar.DAY_OF_MONTH);
            boolean we = (k % 7) >= 5;
            int n = jours.optInt(d, 0);
            SpannableStringBuilder t = new SpannableStringBuilder(String.valueOf(jour));
            t.append("\n");
            String pts = n <= 0 ? " " : n == 1 ? "•" : n == 2 ? "••" : "•••";
            int s0 = t.length();
            t.append(pts);
            t.setSpan(new ForegroundColorSpan(estAuj ? 0xFF11151C : 0xFF8FB0E3), s0, t.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            t.setSpan(new RelativeSizeSpan(0.8f), s0, t.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            v.setTextViewText(idc, t);
            v.setTextColor(idc, estAuj ? 0xFF11151C : we ? 0xFF98A1B1 : 0xFFE7EBF1);
            v.setInt(idc, "setBackgroundResource", estAuj ? R.drawable.w_auj : 0);
            v.setOnClickPendingIntent(idc, WidgetCagnotte.ouvrir(ctx, "ajouter", d, 7000 + k));
        }
        m.updateAppWidget(id, v);
    }
}
