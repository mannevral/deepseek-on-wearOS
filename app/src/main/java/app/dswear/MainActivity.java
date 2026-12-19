package app.dswear;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Компактный клиент DeepSeek для Wear OS: web-версия чата с входом в аккаунт
 * (без API-ключей). Сессия хранится в cookie/localStorage WebView.
 */
public class MainActivity extends Activity {

    private static final String URL = "https://chat.deepseek.com/";
    /** Ширина виртуального viewport в CSS-пикселях: сайт рендерится как на мини-телефоне и сжимается под часы. */
    private static final int VIEW_W = 380;

    private WebView web;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        web = new WebView(this);
        web.setLayoutParams(new ViewGroup.LayoutParams(-1, -1));
        web.setBackgroundColor(Color.BLACK);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);          // токен сессии лежит в localStorage
        s.setDatabaseEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setBuiltInZoomControls(false);
        s.setSupportZoom(false);
        s.setMediaPlaybackRequiresUserGesture(true);
        // Убираем маркеры WebView, чтобы сайт отдавал обычную мобильную версию
        s.setUserAgentString(s.getUserAgentString()
                .replace("; wv", "").replace("Version/4.0 ", ""));
        //noinspection deprecation
        s.setForceDark(WebSettings.FORCE_DARK_ON);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) {
                fixViewport(v);
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                fixViewport(v);
            }
        });

        // Колесо/безель часов -> прокрутка страницы
        web.setOnGenericMotionListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_SCROLL
                    && e.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
                float d = -e.getAxisValue(MotionEvent.AXIS_SCROLL)
                        * ViewConfiguration.get(this).getScaledVerticalScrollFactor();
                web.scrollBy(0, Math.round(d));
                return true;
            }
            return false;
        });
        web.requestFocus();

        if (b == null || web.restoreState(b) == null) web.loadUrl(URL);
    }

    private void fixViewport(WebView v) {
        v.evaluateJavascript("(function(){var m=document.querySelector('meta[name=viewport]');"
                + "if(!m){m=document.createElement('meta');m.name='viewport';"
                + "(document.head||document.documentElement).appendChild(m);}"
                + "m.content='width=" + VIEW_W + ",user-scalable=no';})()", null);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onPause() {
        super.onPause();
        CookieManager.getInstance().flush();   // не потерять сессию
        web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }
}
