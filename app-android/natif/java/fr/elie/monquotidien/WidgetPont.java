package fr.elie.monquotidien;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/** Pont entre la page Mon quotidien et les widgets :
 *  - maj({cagnotte, agenda}) : la page envoie les données (texte JSON) et les widgets se redessinent ;
 *  - l'événement « action » : la page apprend qu'on a touché un widget (ajouter un jour, dépense, gain…). */
@CapacitorPlugin(name = "WidgetPont")
public class WidgetPont extends Plugin {
    public static final String PREFS = "mq_widgets";
    private static final Object VERROU = new Object();
    private static WidgetPont actif = null;

    @Override
    public void load() {
        actif = this;
        MajFond.planifier(getContext());
        if (getActivity() != null) envoyer(getActivity().getIntent());
    }

    /** Ranger les données envoyées par la page (l'appli ou la mise à jour en fond) et redessiner les widgets. */
    static void enregistrer(Context ctx, String cagnotte, String agenda, String notion) {
        SharedPreferences.Editor e = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        if (cagnotte != null) e.putString("cagnotte", cagnotte);
        if (agenda != null) e.putString("agenda", agenda);
        if (notion != null) e.putString("notion", notion);
        e.apply();
        WidgetAgenda.toutMettreAJour(ctx);
        WidgetCagnotte.toutMettreAJour(ctx);
        WidgetBande.toutMettreAJour(ctx);
    }

    /** Une tâche cochée ou décochée dans la fenêtre du jour : mise de côté jusqu'à ce que la page la prenne. */
    static void ajouterCoche(Context ctx, JSONObject c) {
        synchronized (VERROU) {
            SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray l;
            try { l = new JSONArray(p.getString("coches", "[]")); } catch (Exception e) { l = new JSONArray(); }
            l.put(c);
            p.edit().putString("coches", l.toString()).commit();
        }
        signaler("coches", null);
    }

    static String prendreCoches(Context ctx) {
        synchronized (VERROU) {
            SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String l = p.getString("coches", "[]");
            p.edit().remove("coches").commit();
            return l;
        }
    }

    /** Prévenir la page (si l'appli tourne) : « mouvements », « coches », « apps »… */
    static void signaler(String evenement, JSObject donnees) {
        WidgetPont w = actif;
        if (w != null) w.notifyListeners(evenement, donnees != null ? donnees : new JSObject(), true);
    }

    /** Les mouvements notés depuis le widget, pris une seule fois (puis effacés). */
    static String prendre(Context ctx) {
        synchronized (VERROU) {
            SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String l = p.getString("mouvements", "[]");
            p.edit().remove("mouvements").commit();
            return l;
        }
    }

    /** Un mouvement noté depuis le widget (fenêtre − / +) : mis de côté jusqu'à ce que la page le prenne. */
    static void ajouterMouvement(Context ctx, JSONObject mv) {
        synchronized (VERROU) {
            SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            JSONArray l;
            try { l = new JSONArray(p.getString("mouvements", "[]")); } catch (Exception e) { l = new JSONArray(); }
            l.put(mv);
            p.edit().putString("mouvements", l.toString()).commit();
        }
        signaler("mouvements", null);   // l'appli tourne en fond : elle le prend tout de suite
    }

    @PluginMethod
    public void prendreCoches(PluginCall call) {
        JSObject r = new JSObject();
        r.put("liste", prendreCoches(getContext()));
        call.resolve(r);
    }

    @PluginMethod
    public void prendreMouvements(PluginCall call) {
        JSObject r = new JSObject();
        r.put("liste", prendre(getContext()));
        call.resolve(r);
    }

    @Override
    protected void handleOnNewIntent(Intent intent) {
        super.handleOnNewIntent(intent);
        envoyer(intent);
    }

    private void envoyer(Intent i) {
        if (i == null) return;
        String a = i.getStringExtra("mq_action");
        if (a == null) return;
        JSObject o = new JSObject();
        o.put("action", a);
        String d = i.getStringExtra("mq_date");
        if (d != null) o.put("date", d);
        String q = i.getStringExtra("mq_quoi");
        if (q != null) o.put("quoi", q);
        i.removeExtra("mq_action");
        i.removeExtra("mq_date");
        i.removeExtra("mq_quoi");
        notifyListeners("action", o, true);   // gardé jusqu'à ce que la page écoute (démarrage à froid)
    }

    @PluginMethod
    public void maj(PluginCall call) {
        enregistrer(getContext(), call.getString("cagnotte"), call.getString("agenda"), call.getString("notion"));
        call.resolve();
    }
}
