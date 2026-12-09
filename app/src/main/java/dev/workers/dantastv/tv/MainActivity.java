package dev.workers.dantastv.tv;

import android.app.Activity;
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
    private FrameLayout raiz;
    private View telaCheia;
    private WebChromeClient.CustomViewCallback telaCheiaCb;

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
                return h == null || !(h.endsWith("workers.dev"));
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View v, CustomViewCallback cb) {
                telaCheia = v; telaCheiaCb = cb;
                raiz.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                web.setVisibility(View.GONE);
            }
            @Override
            public void onHideCustomView() {
                if (telaCheia != null) { raiz.removeView(telaCheia); telaCheia = null; }
                web.setVisibility(View.VISIBLE);
                if (telaCheiaCb != null) { telaCheiaCb.onCustomViewHidden(); telaCheiaCb = null; }
            }
        });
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
                "(function(){try{if(document.fullscreenElement||document.body.classList.contains('cheia')){telaCheia();return 'ok'}if(document.body.classList.contains('edit')){setEdit(false);return 'ok'}}catch(e){}return 'sair'})()",
                v -> { if (v != null && v.contains("sair")) { if (web.canGoBack()) web.goBack(); else finish(); } });
            return true;
        }
        return super.onKeyDown(code, e);
    }

    @Override protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); web.saveState(o); }
    @Override protected void onPause() { super.onPause(); web.onPause(); }
    @Override protected void onResume() { super.onResume(); web.onResume(); esconderBarras(); }
}
