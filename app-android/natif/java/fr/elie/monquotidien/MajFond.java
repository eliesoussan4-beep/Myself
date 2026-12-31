package fr.elie.monquotidien;

import android.annotation.SuppressLint;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONObject;

/** Mise à jour des widgets sans ouvrir l'appli : toutes les 30 min environ, Android lance ce travail.
 *  Il ouvre Mon quotidien en cachette (« ?fond=1 ») : la page récupère les changements des autres appareils,
 *  ajoute les mouvements notés depuis le widget, recalcule la cagnotte et l'agenda, puis prévient qu'elle a fini. */
public class MajFond extends JobService {
    static final int ID = 4242;
    static final String ADRESSE = "https://eliesoussan4-beep.github.io/Myself/index.html?fond=1";
    private final Handler main = new Handler(Looper.getMainLooper());
    private WebView vue;
    private JobParameters travail;

    static void planifier(Context ctx) {
        try {
            JobScheduler js = (JobScheduler) ctx.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js == null || js.getPendingJob(ID) != null) return;
            JobInfo j = new JobInfo.Builder(ID, new ComponentName(ctx, MajFond.class))
                .setPeriodic(30 * 60 * 1000L)
                .setPersisted(true)
                .build();
            js.schedule(j);
        } catch (Exception e) { /* pas grave : l'appli mettra à jour en s'ouvrant */ }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    public boolean onStartJob(JobParameters p) {
        travail = p;
        try {
            vue = new WebView(getApplicationContext());
            WebSettings s = vue.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setDatabaseEnabled(true);
            vue.setWebViewClient(new WebViewClient());
            vue.addJavascriptInterface(new Pont(), "MQNatif");
            vue.loadUrl(ADRESSE);
            main.postDelayed(this::finir, 50000);   // au plus 50 s
            return true;
        } catch (Throwable e) {
            vue = null;
            return false;
        }
    }

    @Override
    public boolean onStopJob(JobParameters p) {
        travail = null;
        finir();
        return true;
    }

    private void finir() {
        main.removeCallbacksAndMessages(null);
        if (vue != null) { try { vue.stopLoading(); vue.destroy(); } catch (Throwable e) { /* rien */ } vue = null; }
        if (travail != null) { JobParameters p = travail; travail = null; jobFinished(p, false); }
    }

    /** Ce que la page peut appeler (window.MQNatif). */
    class Pont {
        @JavascriptInterface
        public void maj(String json) {
            try {
                JSONObject o = new JSONObject(json);
                WidgetPont.enregistrer(getApplicationContext(), o.has("cagnotte") ? o.optString("cagnotte") : null, o.has("agenda") ? o.optString("agenda") : null, o.has("notion") ? o.optString("notion") : null);
            } catch (Exception e) { /* rien */ }
        }

        @JavascriptInterface
        public String prendreMouvements() {
            return WidgetPont.prendre(getApplicationContext());
        }

        @JavascriptInterface
        public String prendreCoches() {
            return WidgetPont.prendreCoches(getApplicationContext());
        }

        @JavascriptInterface
        public void fini() {
            main.post(MajFond.this::finir);
        }
    }
}
