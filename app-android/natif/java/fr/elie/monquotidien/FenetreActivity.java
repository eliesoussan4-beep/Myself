package fr.elie.monquotidien;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Bundle;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import com.getcapacitor.JSObject;

/** « + Plateau » et « Noter » de la bande : la vraie page Backstage, ouverte seule par-dessus l'écran d'accueil
 *  (fond transparent : on ne voit que la fenêtre). Les données sont les mêmes que dans l'appli. */
public class FenetreActivity extends Activity {
    static final String BASE = "https://eliesoussan4-beep.github.io/Myself/";
    private WebView vue;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        overridePendingTransition(0, 0);   // pas d'animation d'ouverture
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);   // jusque sous les barres du haut et du bas
        String quoi = "plateau".equals(getIntent().getStringExtra("quoi")) ? "plateau" : "noter";
        vue = new WebView(this);
        vue.setBackgroundColor(0);
        WebSettings s = vue.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        vue.setWebViewClient(new WebViewClient());
        vue.addJavascriptInterface(new Pont(), "MQFen");
        setContentView(vue, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        vue.loadUrl(BASE + "backstage/index.html?fenetre=" + quoi);
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(0, 0);   // pas d'animation de fermeture
    }

    @Override
    public void onBackPressed() {
        if (vue != null && vue.canGoBack()) vue.goBack();   // ferme le volet, comme dans l'appli
        else finish();
    }

    @Override
    protected void onDestroy() {
        // l'appli (si elle tourne) relit Backstage : plateau ajouté, scène notée…
        JSObject o = new JSObject();
        o.put("app", "backstage");
        WidgetPont.signaler("apps", o);
        if (vue != null) { try { vue.destroy(); } catch (Throwable e) { /* rien */ } vue = null; }
        super.onDestroy();
    }

    class Pont {
        @JavascriptInterface
        public void fermer() {
            runOnUiThread(FenetreActivity.this::finish);
        }
    }
}
