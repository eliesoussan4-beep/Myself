package fr.elie.monquotidien;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;
import java.text.Normalizer;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Widget « Backstage » sur une ligne : + Plateau, Noter, puis tes pages Notion (icône et nom).
 *  Assez large, il montre les 7 pages ; plus étroit, une flèche › affiche les suivantes. */
public class WidgetBande extends AppWidgetProvider {
    static final String SUITE = "fr.elie.monquotidien.BANDE_SUITE";
    static final int[] SLOTS = {R.id.wb_s0, R.id.wb_s1, R.id.wb_s2, R.id.wb_s3, R.id.wb_s4, R.id.wb_s5, R.id.wb_s6};
    static final int[] ICONES = {R.id.wb_i0, R.id.wb_i1, R.id.wb_i2, R.id.wb_i3, R.id.wb_i4, R.id.wb_i5, R.id.wb_i6};
    static final int[] NOMS = {R.id.wb_t0, R.id.wb_t1, R.id.wb_t2, R.id.wb_t3, R.id.wb_t4, R.id.wb_t5, R.id.wb_t6};

    @Override
    public void onUpdate(Context ctx, AppWidgetManager m, int[] ids) {
        for (int id : ids) dessiner(ctx, m, id);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager m, int id, Bundle options) {
        dessiner(ctx, m, id);   // on l'a agrandi ou rétréci
    }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        super.onReceive(ctx, intent);
        if (SUITE.equals(intent.getAction())) {
            int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1);
            if (id < 0) return;
            SharedPreferences p = ctx.getSharedPreferences(WidgetPont.PREFS, Context.MODE_PRIVATE);
            p.edit().putInt("bande_page_" + id, p.getInt("bande_page_" + id, 0) + 1).apply();
            dessiner(ctx, AppWidgetManager.getInstance(ctx), id);
        }
    }

    static void toutMettreAJour(Context ctx) {
        AppWidgetManager m = AppWidgetManager.getInstance(ctx);
        for (int id : m.getAppWidgetIds(new ComponentName(ctx, WidgetBande.class))) dessiner(ctx, m, id);
    }

    static int icone(String nom) {
        String n = Normalizer.normalize(nom == null ? "" : nom, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
        if (n.startsWith("texte")) return R.drawable.ic_n_textes;
        if (n.startsWith("vrac")) return R.drawable.ic_n_vrac;
        if (n.startsWith("sujet")) return R.drawable.ic_n_sujets;
        if (n.startsWith("video")) return R.drawable.ic_n_videos;
        if (n.startsWith("note")) return R.drawable.ic_n_notes;
        if (n.startsWith("idee")) return R.drawable.ic_n_idees;
        if (n.startsWith("impro")) return R.drawable.ic_n_impros;
        return R.drawable.ic_n_page;
    }

    static PendingIntent fenetre(Context ctx, String quoi, int code) {
        Intent i = new Intent(ctx, FenetreActivity.class);
        i.putExtra("quoi", quoi);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        return PendingIntent.getActivity(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void dessiner(Context ctx, AppWidgetManager m, int id) {
        SharedPreferences p = ctx.getSharedPreferences(WidgetPont.PREFS, Context.MODE_PRIVATE);
        JSONArray l;
        try { l = new JSONArray(p.getString("notion", "[]")); } catch (Exception e) { l = new JSONArray(); }
        int total = Math.min(l.length(), 50);

        // combien de pages tiennent : largeur du widget − Plateau/Noter (≈ 96 dp) − marges ; ≈ 52 dp par page
        int largeur = 250;
        try { Bundle o = m.getAppWidgetOptions(id); if (o != null && o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) > 0) largeur = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH); } catch (Exception e) { /* largeur par défaut */ }
        int place = largeur - 14 - 84 - 9;
        int cap = Math.max(1, Math.min(7, place / 52));
        boolean fleche = total > cap;
        if (fleche) cap = Math.max(1, Math.min(7, (place - 32) / 52));
        int pages = Math.max(1, (total + cap - 1) / cap);
        int page = p.getInt("bande_page_" + id, 0) % pages;

        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_bande);
        v.setOnClickPendingIntent(R.id.wb_plateau, fenetre(ctx, "plateau", 5001));
        v.setOnClickPendingIntent(R.id.wb_noter, fenetre(ctx, "noter", 5002));
        for (int k = 0; k < 7; k++) {
            int i = page * cap + k;
            if (k >= cap || (total > 0 && i >= total) || (total == 0 && k > 0)) { v.setViewVisibility(SLOTS[k], View.GONE); continue; }
            v.setViewVisibility(SLOTS[k], View.VISIBLE);
            if (total == 0) {   // pas encore reçu la liste : ouvrir l'appli une fois
                v.setTextViewText(NOMS[k], "Ouvre l’appli");
                v.setImageViewResource(ICONES[k], R.drawable.ic_n_page);
                v.setOnClickPendingIntent(SLOTS[k], WidgetCagnotte.ouvrir(ctx, "backstage", null, 5003));
                continue;
            }
            JSONObject x = l.optJSONObject(i);
            String nom = x != null ? x.optString("nom") : "", url = x != null ? x.optString("url") : "";
            v.setTextViewText(NOMS[k], nom);
            v.setImageViewResource(ICONES[k], icone(nom));
            if (!url.isEmpty()) {
                Intent vue = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                vue.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                v.setOnClickPendingIntent(SLOTS[k], PendingIntent.getActivity(ctx, 5100 + (id % 1000) * 10 + k, vue, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            }
        }
        v.setViewVisibility(R.id.wb_suite, fleche ? View.VISIBLE : View.GONE);
        if (fleche) {
            Intent s = new Intent(ctx, WidgetBande.class);
            s.setAction(SUITE);
            s.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
            v.setOnClickPendingIntent(R.id.wb_suite, PendingIntent.getBroadcast(ctx, 5900 + (id % 1000), s, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        }
        m.updateAppWidget(id, v);
    }
}
