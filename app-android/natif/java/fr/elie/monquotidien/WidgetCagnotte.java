package fr.elie.monquotidien;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import org.json.JSONObject;

/** Widget « Cagnotte » : le montant, et − / + pour noter une dépense ou une rentrée. */
public class WidgetCagnotte extends AppWidgetProvider {

    @Override
    public void onUpdate(Context ctx, AppWidgetManager m, int[] ids) {
        for (int id : ids) dessiner(ctx, m, id);
    }

    static void toutMettreAJour(Context ctx) {
        AppWidgetManager m = AppWidgetManager.getInstance(ctx);
        for (int id : m.getAppWidgetIds(new ComponentName(ctx, WidgetCagnotte.class))) dessiner(ctx, m, id);
    }

    /** Ouvre Mon quotidien avec une action (la page la reçoit par WidgetPont). */
    static PendingIntent ouvrir(Context ctx, String action, String date, int code) {
        Intent i = new Intent(ctx, MainActivity.class);
        i.putExtra("mq_action", action);
        if (date != null) i.putExtra("mq_date", date);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** − / + : la petite fenêtre par-dessus l'écran d'accueil (sans ouvrir l'appli). */
    static PendingIntent fenetre(Context ctx, int signe, int code) {
        Intent i = new Intent(ctx, MouvementActivity.class);
        i.putExtra("signe", signe);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
        return PendingIntent.getActivity(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void dessiner(Context ctx, AppWidgetManager m, int id) {
        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_cagnotte);
        String montant = "—", sous = "Ouvre Mon quotidien";
        boolean neg = false;
        try {
            JSONObject o = new JSONObject(ctx.getSharedPreferences(WidgetPont.PREFS, Context.MODE_PRIVATE).getString("cagnotte", "{}"));
            montant = o.optString("montant", montant);
            sous = o.optString("sous", sous);
            neg = o.optBoolean("neg", false);
        } catch (Exception e) { /* rien encore */ }
        v.setTextViewText(R.id.wc_montant, montant);
        v.setTextColor(R.id.wc_montant, neg ? 0xFFE58A84 : 0xFFE7EBF1);
        v.setTextViewText(R.id.wc_sous, sous);
        v.setOnClickPendingIntent(R.id.wc_moins, fenetre(ctx, -1, 9001));
        v.setOnClickPendingIntent(R.id.wc_plus, fenetre(ctx, 1, 9002));
        v.setOnClickPendingIntent(R.id.wc_corps, ouvrir(ctx, "thunes", null, 9003));
        m.updateAppWidget(id, v);
    }
}
