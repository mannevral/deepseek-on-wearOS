package app.dswear;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewConfiguration;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;

/**
 * DeepSeek Wear OS web client.
 * Uses the official chat.deepseek.com website and normal WebView cookies;
 * no API key, API client or external backend.
 */
public class MainActivity extends Activity {
    private static final String TAG = "DeepSeekWear";
    private static final String URL = "https://chat.deepseek.com/";
    private static final int VIEW_W = 380;

    private WebView web;
    private boolean webDestroyed;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        try {
            createWebView(state);
        } catch (RuntimeException e) {
            Log.e(TAG, "WebView initialization failed", e);
            showError("Не удалось запустить WebView. Проверь, что Android System WebView или Chrome включён и обновлён.");
        }
    }

    private void createWebView(Bundle state) {
        web = new WebView(getApplicationContext());
        web.setBackgroundColor(Color.BLACK);
        web.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(web);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);

        // Keep the normal mobile browser identity, but remove the Android WebView marker.
        String userAgent = settings.getUserAgentString();
        if (userAgent != null) {
            settings.setUserAgentString(userAgent.replace("; wv", "").replace("Version/4.0 ", ""));
        }

        CookieManager cookies = CookieManager.getInstance();
        cookies.setAcceptCookie(true);
        cookies.setAcceptThirdPartyCookies(web, true);

        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                applyViewport(view);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request,
                                        WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request.isForMainFrame()) {
                    Log.w(TAG, "Main page load error: " + error.getDescription());
                }
            }

            @Override
            public boolean onRenderProcessGone(WebView view,
                                               android.webkit.RenderProcessGoneDetail detail) {
                Log.e(TAG, "WebView renderer process exited; crashed=" + detail.didCrash());
                if (web == view) {
                    webDestroyed = true;
                    web = null;
                    view.destroy();
                    showError("Веб-движок Android завершил работу. Нажми «Перезапустить», чтобы открыть DeepSeek снова.");
                }
                return true;
            }
        });

        web.setOnGenericMotionListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_SCROLL
                    && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
                float distance = -event.getAxisValue(MotionEvent.AXIS_SCROLL)
                        * ViewConfiguration.get(this).getScaledVerticalScrollFactor();
                view.scrollBy(0, Math.round(distance));
                return true;
            }
            return false;
        });

        web.requestFocus();
        if (state == null || web.restoreState(state) == null) {
            web.loadUrl(URL);
        }
    }

    private void applyViewport(WebView view) {
        if (view == null || webDestroyed) return;
        view.evaluateJavascript(
                "(function(){var m=document.querySelector('meta[name=viewport]');" +
                "if(!m){m=document.createElement('meta');m.name='viewport';" +
                "(document.head||document.documentElement).appendChild(m);}" +
                "m.content='width=" + VIEW_W + ",user-scalable=no';})()", null);
    }

    private void showError(String message) {
        TextView error = new TextView(this);
        error.setTextColor(Color.WHITE);
        error.setBackgroundColor(Color.BLACK);
        error.setTextSize(14);
        error.setPadding(24, 32, 24, 24);
        error.setText(message + "\n\n");
        error.setGravity(android.view.Gravity.CENTER_VERTICAL);

        android.widget.Button retry = new android.widget.Button(this);
        retry.setText("Перезапустить");
        retry.setOnClickListener(v -> {
            webDestroyed = false;
            recreate();
        });

        android.widget.LinearLayout layout = new android.widget.LinearLayout(this);
        layout.setOrientation(android.widget.LinearLayout.VERTICAL);
        layout.setBackgroundColor(Color.BLACK);
        layout.setPadding(16, 16, 16, 16);
        layout.addView(error, new android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        layout.addView(retry, new android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(layout);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        if (web != null && !webDestroyed) {
            try { web.saveState(out); } catch (RuntimeException e) {
                Log.w(TAG, "Could not save WebView state", e);
            }
        }
        super.onSaveInstanceState(out);
    }

    @Override
    protected void onPause() {
        if (web != null && !webDestroyed) {
            try { web.onPause(); } catch (RuntimeException e) {
                Log.w(TAG, "WebView pause failed", e);
            }
        }
        try { CookieManager.getInstance().flush(); } catch (RuntimeException e) {
            Log.w(TAG, "Cookie flush failed", e);
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null && !webDestroyed) {
            try { web.onResume(); } catch (RuntimeException e) {
                Log.w(TAG, "WebView resume failed", e);
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (web != null && !webDestroyed && web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (web != null && !webDestroyed) {
            webDestroyed = true;
            try {
                web.stopLoading();
                web.setWebChromeClient(null);
                web.setWebViewClient(null);
                web.removeAllViews();
                web.destroy();
            } catch (RuntimeException e) {
                Log.w(TAG, "WebView cleanup failed", e);
            }
            web = null;
        }
        super.onDestroy();
    }
}
