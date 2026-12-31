package fr.elie.monquotidien;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** La fenêtre ouverte en touchant un jour du widget Agenda :
 *  les choses du jour rangées par catégorie (scène et boulot d'abord, puis Arsenal…),
 *  les événements avec leur heure, les tâches à cocher directement, et le bouton rond + (Tâche, Événement, Plateau). */
public class JourActivity extends Activity {
    private String date;

    private int dp(float v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    private GradientDrawable forme(int fond, int bord, float rayon) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fond);
        g.setCornerRadius(dp(rayon));
        if (bord != 0) g.setStroke(dp(2), bord);
        return g;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.popup_jour);
        getWindow().setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), ViewGroup.LayoutParams.WRAP_CONTENT);

        date = getIntent().getStringExtra("mq_date");
        if (date == null) date = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
        String titre = date;
        try {
            Date x = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(date);
            titre = new SimpleDateFormat("EEEE d MMMM", Locale.FRENCH).format(x);
            titre = titre.substring(0, 1).toUpperCase(Locale.FRENCH) + titre.substring(1);
        } catch (Exception e) { /* on garde la date brute */ }
        ((TextView) findViewById(R.id.pj_titre)).setText(titre);
        findViewById(R.id.pj_fermer).setOnClickListener(v -> finish());
        findViewById(R.id.pj_tache).setOnClickListener(v -> ouvrir("tache"));
        findViewById(R.id.pj_evenement).setOnClickListener(v -> ouvrir("evenement"));
        findViewById(R.id.pj_plateau).setOnClickListener(v -> ouvrir("plateau"));
        findViewById(R.id.pj_plus).setOnClickListener(v -> ouvrir(null));
        dessiner();
    }

    private void dessiner() {
        JSONArray l = WidgetAgenda.jours(this).optJSONArray(date);
        int n = l == null ? 0 : l.length();
        ((TextView) findViewById(R.id.pj_sous)).setText(n == 0 ? "Rien de prévu" : n == 1 ? "1 chose prévue" : n + " choses prévues");
        LinearLayout liste = findViewById(R.id.pj_liste);
        liste.removeAllViews();

        // Ranger par catégorie, dans l'ordre de priorité (la page envoie déjà la liste triée)
        Map<String, List<JSONObject>> groupes = new LinkedHashMap<>();
        List<JSONObject> tous = new ArrayList<>();
        for (int i = 0; i < n; i++) { JSONObject x = l.optJSONObject(i); if (x != null) tous.add(x); }
        tous.sort((a, b) -> a.optInt("p", 2) != b.optInt("p", 2) ? a.optInt("p", 2) - b.optInt("p", 2)
            : a.optString("n").compareTo(b.optString("n")) != 0 ? a.optString("n").compareTo(b.optString("n"))
            : a.optInt("e", 0) != b.optInt("e", 0) ? b.optInt("e", 0) - a.optInt("e", 0)
            : a.optString("h", "99").compareTo(b.optString("h", "99")));
        for (JSONObject x : tous) {
            String g = x.optString("n", "");
            if (!groupes.containsKey(g)) groupes.put(g, new ArrayList<>());
            groupes.get(g).add(x);
        }
        for (Map.Entry<String, List<JSONObject>> g : groupes.entrySet()) {
            List<JSONObject> its = g.getValue();
            TextView h = new TextView(this);
            h.setText(g.getKey().isEmpty() ? "Sans catégorie" : g.getKey());
            h.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            h.setTypeface(Typeface.DEFAULT_BOLD);
            h.setTextColor(WidgetAgenda.couleur(its.get(0).optString("nc"), WidgetAgenda.DIM));
            h.setPadding(dp(4), dp(liste.getChildCount() == 0 ? 0 : 8), 0, dp(4));
            liste.addView(h);
            for (JSONObject x : its) liste.addView(ligne(x));
        }
        // la liste défile si elle est longue (au plus 60 % de l'écran)
        ScrollView sv = findViewById(R.id.pj_defile);
        int largeur = (int) (getResources().getDisplayMetrics().widthPixels * 0.92) - dp(36);
        liste.measure(View.MeasureSpec.makeMeasureSpec(largeur, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        ViewGroup.LayoutParams lp = sv.getLayoutParams();
        lp.height = Math.min(liste.getMeasuredHeight(), (int) (getResources().getDisplayMetrics().heightPixels * 0.6));
        sv.setLayoutParams(lp);
    }

    private View ligne(JSONObject x) {
        boolean ev = x.optInt("e", 0) == 1, fait = x.optInt("f", 0) == 1;
        int c = WidgetAgenda.couleur(x.optString("c"), WidgetAgenda.DIM);
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackgroundResource(R.drawable.pm_ligne);
        r.setPadding(dp(12), dp(9), dp(12), dp(9));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(5));
        r.setLayoutParams(lp);

        TextView gauche = new TextView(this);
        gauche.setGravity(Gravity.CENTER);
        gauche.setTextColor(0xFFFFFFFF);
        gauche.setTypeface(Typeface.DEFAULT_BOLD);
        String heure = x.optString("h");
        if (ev) {
            // l'heure dans une pastille de la couleur de la catégorie (ou un rond si pas d'heure)
            gauche.setText(heure.isEmpty() ? "" : heure);
            gauche.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            gauche.setBackground(forme(c, 0, heure.isEmpty() ? 99 : 8));
            gauche.setPadding(heure.isEmpty() ? dp(5) : dp(7), dp(3), heure.isEmpty() ? dp(5) : dp(7), dp(3));
        } else {
            // une case à cocher : on coche ici, l'Organisation enregistre dès que l'appli s'ouvre (ou tout de suite si elle tourne)
            gauche.setText(fait ? "✓" : "");
            gauche.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            gauche.setBackground(forme(fait ? c : 0xFFFFFFFF, c, 7));
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(dp(24), dp(24));
            gauche.setLayoutParams(cl);
            r.setOnClickListener(v -> cocher(x, !fait));
        }
        r.addView(gauche);

        TextView t = new TextView(this);
        t.setText(x.optString("t"));
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setTextColor(fait ? WidgetAgenda.DIM : WidgetAgenda.TX);
        if (fait) t.setPaintFlags(t.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(dp(10), 0, 0, 0);
        t.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(t);
        return r;
    }

    private void cocher(JSONObject x, boolean fait) {
        try {
            JSONObject c = new JSONObject();
            c.put("id", x.optString("id"));
            c.put("d", x.optString("dr", date));
            c.put("fait", fait);
            if (x.optInt("late", 0) == 1) c.put("late", true);
            // tout de suite à l'écran et dans le widget
            JSONObject agenda = new JSONObject(getSharedPreferences(WidgetPont.PREFS, Context.MODE_PRIVATE).getString("agenda", "{}"));
            JSONObject jours = agenda.optJSONObject("jours");
            JSONArray l = jours != null ? jours.optJSONArray(date) : null;
            for (int i = 0; l != null && i < l.length(); i++) {
                JSONObject y = l.optJSONObject(i);
                if (y != null && y.optString("id").equals(x.optString("id"))) y.put("f", fait ? 1 : 0);
            }
            getSharedPreferences(WidgetPont.PREFS, Context.MODE_PRIVATE).edit().putString("agenda", agenda.toString()).apply();
            WidgetAgenda.toutMettreAJour(this);
            WidgetPont.ajouterCoche(this, c);
        } catch (Exception e) { /* rien */ }
        dessiner();
    }

    private void ouvrir(String quoi) {
        Intent i = new Intent(this, MainActivity.class);
        i.putExtra("mq_action", "ajouter");
        i.putExtra("mq_date", date);
        if (quoi != null) i.putExtra("mq_quoi", quoi);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(i);
        finish();
    }
}
