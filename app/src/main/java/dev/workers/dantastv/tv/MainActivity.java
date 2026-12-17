package dev.workers.dantastv.tv;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.RecognitionListener;
import android.Manifest;
import android.os.Build;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.Environment;
import android.provider.Settings;
import java.io.File;
import android.webkit.JavascriptInterface;
import java.util.ArrayList;
import org.json.JSONObject;
import android.graphics.Color;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

public class MainActivity extends Activity {
    private static final String URL = "https://dantas-tv.jobdantas6.workers.dev/";
    private WebView web;
    private static final int VOZ = 77;
    private static final int PERM_MIC = 78;
    private SpeechRecognizer rec;
    private long baixando = -1;
    private BroadcastReceiver fimDownload;
    private FrameLayout raiz;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        raiz = new FrameLayout(this);
        raiz.setBackgroundColor(Color.parseColor("#0b0f0d"));
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0b0f0d"));
        WebSettings w = web.getSettings();
        w.setJavaScriptEnabled(true);
        w.setDomStorageEnabled(true);
        w.setDatabaseEnabled(true);
        w.setMediaPlaybackRequiresUserGesture(false);
        w.setLoadWithOverviewMode(true);
        w.setUseWideViewPort(true);
        w.setUserAgentString(w.getUserAgentString() + " DantasTV-App");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String h = r.getUrl().getHost();
                if (h != null && h.endsWith("workers.dev")) return false;
                if (r.isForMainFrame() && r.hasGesture()) abrirFora(r.getUrl().toString());
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new Nativo(), "DTVNativo");
        web.setFocusable(true);
        web.setFocusableInTouchMode(true);
        raiz.addView(web, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(raiz);
        esconderBarras();
        if (s != null) web.restoreState(s); else web.loadUrl(URL);
        web.requestFocus();
    }

    private void esconderBarras() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override
    public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) esconderBarras(); }

    @Override
    public boolean onKeyDown(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_BACK) {
            web.evaluateJavascript(
                "(function(){try{if(document.body.classList.contains('cheia')){telaCheia();return 'ok'}if(document.body.classList.contains('edit')){setEdit(false);return 'ok'}}catch(e){}return 'sair'})()",
                v -> { if (v != null && v.contains("sair")) { if (web.canGoBack()) web.goBack(); else finish(); } });
            return true;
        }
        return super.onKeyDown(code, e);
    }

    private boolean temIntentVoz() {
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        return getPackageManager().queryIntentActivities(i, 0).size() > 0;
    }

    private void abrirFora(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            js("window.toast&&toast('Instale o app desse serviço pra abrir por aqui.',4000)");
        }
    }

    private int minhaVersao() {
        try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode; } catch (Exception e) { return 0; }
    }

    private void atualizarApp(String url) {
        try {
            if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
                js("window.toast&&toast('🔄 Ative <b>Permitir desta fonte</b> pro Dantas TV, volte e aperte <b>Atualizar</b> de novo.',9000)");
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
                } catch (Exception e) {
                    js("window.toast&&toast('🔄 Nas configurações do aparelho, libere o Dantas TV pra instalar apps (fontes desconhecidas) e tente de novo.',9000)");
                }
                return;
            }
            File f = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "dantastv.apk");
            if (f.exists()) f.delete();
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            r.setTitle("Dantas TV");
            r.setDescription("Baixando a nova versão");
            r.setMimeType("application/vnd.android.package-archive");
            r.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, "dantastv.apk");
            baixando = dm.enqueue(r);
            if (fimDownload == null) {
                fimDownload = new BroadcastReceiver() {
                    @Override public void onReceive(Context c, Intent i) {
                        long id = i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
                        if (id != baixando) return;
                        instalar(id);
                    }
                };
                IntentFilter fl = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
                if (Build.VERSION.SDK_INT >= 33) registerReceiver(fimDownload, fl, Context.RECEIVER_EXPORTED);
                else registerReceiver(fimDownload, fl);
            }
            js("window.toast&&toast('🔄 Baixando a nova versão do Dantas TV...',8000)");
        } catch (Exception e) {
            js("window.toast&&toast('🔄 Não consegui baixar agora. Tente de novo.',5000)");
        }
    }

    private void instalar(long id) {
        try {
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            Uri u = dm.getUriForDownloadedFile(id);
            if (u == null) { js("window.toast&&toast('🔄 O download falhou. Tente de novo.',5000)"); return; }
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(u, "application/vnd.android.package-archive");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Exception e) {
            js("window.toast&&toast('🔄 Não consegui abrir a instalação. Tente de novo.',5000)");
        }
    }

    private void js(String code) { runOnUiThread(() -> web.evaluateJavascript(code, null)); }

    private void ouvirDireto() {
        if (Build.VERSION.SDK_INT >= 23 && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, PERM_MIC);
            return;
        }
        try {
            if (rec != null) { rec.destroy(); rec = null; }
            rec = SpeechRecognizer.createSpeechRecognizer(this);
            rec.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle b) { js("window.toast&&toast('🎤 Pode falar...',3000)"); }
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float v) {}
                public void onBufferReceived(byte[] b) {}
                public void onEndOfSpeech() {}
                public void onError(int e) { js("window.dtvVoz&&dtvVoz('')"); }
                public void onResults(Bundle b) {
                    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    String t = (r != null && !r.isEmpty()) ? r.get(0) : "";
                    js("window.dtvVoz&&dtvVoz(" + JSONObject.quote(t) + ")");
                }
                public void onPartialResults(Bundle b) {
                    ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (r != null && !r.isEmpty()) js("try{document.getElementById('ytq').value=" + JSONObject.quote(r.get(0)) + "}catch(e){}");
                }
                public void onEvent(int t, Bundle b) {}
            });
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
            i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            rec.startListening(i);
        } catch (Exception e) {
            js("window.dtvVozFim&&dtvVozFim()");
        }
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] p, int[] g) {
        super.onRequestPermissionsResult(req, p, g);
        if (req != PERM_MIC) return;
        if (g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED) ouvirDireto();
        else js("window.dtvVozFim&&dtvVozFim();window.toast&&toast('🎤 Precisa liberar o microfone pro Dantas TV nas configurações do celular.',5000)");
    }

    public class Nativo {
        @JavascriptInterface
        public boolean podeOuvir() {
            return temIntentVoz() || SpeechRecognizer.isRecognitionAvailable(MainActivity.this);
        }
        @JavascriptInterface
        public void ouvir() {
            runOnUiThread(() -> {
                if (temIntentVoz()) {
                    try {
                        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
                        i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale o que quer assistir");
                        startActivityForResult(i, VOZ);
                        return;
                    } catch (Exception e) { }
                }
                ouvirDireto();
            });
        }
        @JavascriptInterface
        public void compartilhar(String texto) {
            runOnUiThread(() -> {
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_TEXT, texto);
                    startActivity(Intent.createChooser(i, "Compartilhar"));
                } catch (Exception e) { }
            });
        }
        @JavascriptInterface
        public int versao() { return minhaVersao(); }
        @JavascriptInterface
        public void atualizar(String url) { runOnUiThread(() -> atualizarApp(url)); }
        @JavascriptInterface
        public void abrir(String url) { runOnUiThread(() -> abrirFora(url)); }
        @JavascriptInterface
        public boolean ehTV() {
            return getPackageManager().hasSystemFeature("android.software.leanback");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != VOZ) return;
        String t = "";
        if (res == RESULT_OK && data != null) {
            ArrayList<String> r = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (r != null && !r.isEmpty()) t = r.get(0);
        }
        if (t.isEmpty() && res != RESULT_OK && res != RESULT_CANCELED && SpeechRecognizer.isRecognitionAvailable(this)) { ouvirDireto(); return; }
        web.evaluateJavascript("window.dtvVoz&&dtvVoz(" + JSONObject.quote(t) + ")", null);
    }

    @Override protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); web.saveState(o); }
    @Override protected void onDestroy() { if (rec != null) rec.destroy(); try { if (fimDownload != null) unregisterReceiver(fimDownload); } catch (Exception e) {} super.onDestroy(); }
    @Override protected void onPause() { super.onPause(); web.onPause(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); esconderBarras(); }
}
