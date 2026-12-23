package fr.elie.monquotidien;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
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

    @Override
    public void load() {
        if (getActivity() != null) envoyer(getActivity().getIntent());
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
        i.removeExtra("mq_action");
        i.removeExtra("mq_date");
        notifyListeners("action", o, true);   // gardé jusqu'à ce que la page écoute (démarrage à froid)
    }

    @PluginMethod
    public void maj(PluginCall call) {
        SharedPreferences.Editor e = getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        String c = call.getString("cagnotte");
        String a = call.getString("agenda");
        if (c != null) e.putString("cagnotte", c);
        if (a != null) e.putString("agenda", a);
        e.apply();
        WidgetAgenda.toutMettreAJour(getContext());
        WidgetCagnotte.toutMettreAJour(getContext());
        call.resolve();
    }
}
