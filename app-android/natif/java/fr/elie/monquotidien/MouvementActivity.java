package fr.elie.monquotidien;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Currency;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** La petite fenêtre « Dépense » / « Rentrée d'argent » ouverte par le − / + du widget Cagnotte,
 *  par-dessus l'écran d'accueil, sans ouvrir l'appli. Le mouvement est mis de côté (SharedPreferences) ;
 *  Mon quotidien l'ajoute à Thunes dès qu'elle s'ouvre (ou tout de suite si elle tourne en fond). */
public class MouvementActivity extends Activity {
    private int signe;
    private String categorie = null;
    private TextView categorieChoisie = null;
    private JSONObject donnees = new JSONObject();
    private EditText montant, libelle;
    private TextView message;

    private int dp(float v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.popup_mouvement);
        Window w = getWindow();
        w.setLayout((int) (getResources().getDisplayMetrics().widthPixels * 0.92), ViewGroup.LayoutParams.WRAP_CONTENT);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);

        signe = getIntent().getIntExtra("signe", -1) < 0 ? -1 : 1;
        try { donnees = new JSONObject(getSharedPreferences(WidgetPont.PREFS, Context.MODE_PRIVATE).getString("cagnotte", "{}")); } catch (Exception e) { donnees = new JSONObject(); }
        JSONObject dev = donnees.optJSONObject("dev");

        ((TextView) findViewById(R.id.pm_titre)).setText(signe < 0 ? "Dépense" : "Rentrée d’argent");
        findViewById(R.id.pm_fermer).setOnClickListener(v -> finish());
        montant = findViewById(R.id.pm_montant);
        libelle = findViewById(R.id.pm_libelle);
        message = findViewById(R.id.pm_msg);
        montant.setHint("Montant (" + (dev != null ? dev.optString("devise", "€") : "€") + ")");
        libelle.setHint(signe < 0 ? "Préciser (si tu veux)" : "D’où ça vient ? (cachet…)");
        libelle.setImeOptions(EditorInfo.IME_ACTION_DONE);
        libelle.setOnEditorActionListener((v, id, ev) -> { if (id == EditorInfo.IME_ACTION_DONE) { enregistrer(); return true; } return false; });

        GridLayout grille = findViewById(R.id.pm_cats);
        LinearLayout puces = findViewById(R.id.pm_recents);
        if (signe < 0) {
            JSONArray cats = donnees.optJSONArray("cats");
            for (int i = 0; cats != null && i < cats.length(); i++) {
                JSONObject c = cats.optJSONObject(i);
                if (c == null) continue;
                final String id = c.optString("id");
                final TextView b = new TextView(this);
                b.setText(c.optString("emoji") + "\n" + c.optString("nom"));
                b.setGravity(Gravity.CENTER);
                b.setTextColor(0xFF18202C);
                b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                b.setMaxLines(2);
                b.setPadding(dp(2), dp(8), dp(2), dp(8));
                b.setBackgroundResource(R.drawable.pm_cat);
                GridLayout.LayoutParams lp = new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
                lp.width = 0;
                lp.setMargins(dp(3), dp(3), dp(3), dp(3));
                b.setLayoutParams(lp);
                b.setOnClickListener(v -> {
                    if (categorieChoisie != null) { categorieChoisie.setBackgroundResource(R.drawable.pm_cat); categorieChoisie.setTextColor(0xFF18202C); }
                    categorie = id; categorieChoisie = b;
                    b.setBackgroundResource(R.drawable.pm_cat_on);
                    b.setTextColor(0xFFFFFFFF);
                    message.setText("");
                });
                grille.addView(b);
            }
            if (grille.getChildCount() == 0) grille.setVisibility(View.GONE);
            findViewById(R.id.pm_recents_zone).setVisibility(View.GONE);
        } else {
            findViewById(R.id.pm_liq_zone).setVisibility(View.GONE);
            grille.setVisibility(View.GONE);
            JSONArray r = donnees.optJSONArray("recents");
            for (int i = 0; r != null && i < r.length(); i++) {
                final String l = r.optString(i);
                if (l.isEmpty()) continue;
                TextView p = new TextView(this);
                p.setText(l);
                p.setTextColor(0xFF18202C);
                p.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                p.setPadding(dp(12), dp(7), dp(12), dp(7));
                p.setBackgroundResource(R.drawable.pm_puce);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, 0, dp(6), 0);
                p.setLayoutParams(lp);
                p.setOnClickListener(v -> { libelle.setText(l); libelle.setSelection(l.length()); });
                puces.addView(p);
            }
            if (puces.getChildCount() == 0) findViewById(R.id.pm_recents_zone).setVisibility(View.GONE);
        }
        // OK à côté du montant : range le clavier
        findViewById(R.id.pm_clavier).setOnClickListener(v -> rangerClavier());
        montant.setImeOptions(EditorInfo.IME_ACTION_DONE);
        montant.setOnEditorActionListener((v, id, ev) -> { if (id == EditorInfo.IME_ACTION_DONE) { rangerClavier(); return true; } return false; });
        TextView ok = findViewById(R.id.pm_ok);
        ok.setOnClickListener(v -> enregistrer());
        montant.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        montant.requestFocus();
    }

    private void rangerClavier() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        View f = getCurrentFocus();
        if (imm != null) imm.hideSoftInputFromWindow((f != null ? f : montant).getWindowToken(), 0);
        if (f != null) f.clearFocus();
    }

    static String formater(double eur, JSONObject dev) {
        String code = "EUR";
        double x = eur;
        if (dev != null && dev.optDouble("taux", 0) > 0) { code = dev.optString("devise", "EUR"); x = eur * dev.optDouble("taux", 1); }
        NumberFormat nf = NumberFormat.getCurrencyInstance(Locale.FRANCE);
        try { nf.setCurrency(Currency.getInstance(code)); } catch (Exception e) { /* devise inconnue : euro */ }
        return (x < 0 ? "−" : "") + nf.format(Math.abs(x));
    }

    private void enregistrer() {
        double v;
        try { v = Double.parseDouble(montant.getText().toString().replace(" ", "").replace("\u00a0", "").replace(",", ".")); } catch (Exception e) { v = 0; }
        if (!(v > 0)) { message.setText("Indique un montant."); return; }
        JSONArray cats = donnees.optJSONArray("cats");
        if (signe < 0 && categorie == null && cats != null && cats.length() > 0) { message.setText("Choisis une catégorie."); return; }
        JSONObject dev = donnees.optJSONObject("dev");
        double taux = dev != null ? dev.optDouble("taux", 0) : 0;
        double enEur = taux > 0 ? v / taux : v;
        double m = signe * Math.round(enEur * 100) / 100.0;
        boolean liquide = signe < 0 && ((Switch) findViewById(R.id.pm_liq)).isChecked();   // compte dans les stats, pas dans la cagnotte
        long t = System.currentTimeMillis();
        try {
            JSONObject mv = new JSONObject();
            mv.put("id", Long.toString(t, 36) + Integer.toString((int) (Math.random() * 1679616), 36));
            mv.put("d", new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date(t)));
            mv.put("m", m);
            mv.put("l", libelle.getText().toString().trim());
            mv.put("t", t);
            if (signe < 0 && categorie != null) mv.put("c", categorie);
            if (liquide) mv.put("liq", true);
            if (taux > 0) { JSONObject d = new JSONObject(); d.put("c", dev.optString("devise")); d.put("v", Math.round(v * 100) / 100.0); mv.put("dev", d); }
            WidgetPont.ajouterMouvement(this, mv);

            // Le widget change tout de suite (le calcul exact sera refait par l'appli à sa prochaine ouverture)
            if (donnees.has("valeur") && !liquide) {
                double nv = donnees.optDouble("valeur", 0) + m;
                donnees.put("valeur", nv);
                donnees.put("montant", formater(nv, dev));
                donnees.put("neg", nv < 0);
            }
            String fait = (signe < 0 ? "− " : "+ ") + formater(enEur, dev) + (liquide ? " en liquide" : "");
            donnees.put("sous", fait + " noté ✓");
            getSharedPreferences(WidgetPont.PREFS, Context.MODE_PRIVATE).edit().putString("cagnotte", donnees.toString()).apply();
            WidgetCagnotte.toutMettreAJour(this);
            Toast.makeText(this, fait + " noté ✓", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            message.setText("Impossible d’enregistrer.");
            return;
        }
        finish();
    }
}
