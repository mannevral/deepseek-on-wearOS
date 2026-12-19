package app.dswear;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoView;

/**
 * DeepSeek Wear OS client powered by an embedded GeckoView (Firefox) engine.
 * Uses the official DeepSeek website and its normal web sign-in/session.
 * No DeepSeek API, API key, or external backend is used.
 */
public class MainActivity extends Activity {
    private static final String TAG = "DeepSeekWear";
    private static final String HOME_URL = "https://chat.deepseek.com/";

    // GeckoRuntime must live for the process lifetime and can only be created once.
    private static GeckoRuntime runtime;

    private FrameLayout root;
    private GeckoView browserView;
    private GeckoSession session;
    private ProgressBar progress;
    private TextView errorText;
    private boolean canGoBack;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        buildLayout();

        try {
            ensureRuntime();
            openSession();
        } catch (RuntimeException | LinkageError error) {
            Log.e(TAG, "GeckoView startup failed", error);
            showError("Не удалось запустить встроенный браузер. Перезапусти приложение. Если ошибка повторится, пришли её разработчику.");
        }
    }

    private void ensureRuntime() {
        if (runtime == null) {
            runtime = GeckoRuntime.create(getApplicationContext());
            runtime.warmUp();
        }
    }

    private void buildLayout() {
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        browserView = new GeckoView(this);
        browserView.setFocusable(true);
        browserView.setFocusableInTouchMode(true);
        root.addView(browserView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        progress.setIndeterminate(true);
        FrameLayout.LayoutParams progressParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(3), Gravity.TOP);
        root.addView(progress, progressParams);

        setContentView(root);
    }

    private void openSession() {
        session = new GeckoSession();
        session.setContentDelegate(new GeckoSession.ContentDelegate() {
            @Override
            public void onCrash(GeckoSession crashedSession) {
                Log.e(TAG, "Gecko content process crashed");
                runOnUiThread(() -> recoverFromCrash());
            }

            @Override
            public void onKill(GeckoSession killedSession) {
                Log.e(TAG, "Gecko content process was killed");
                runOnUiThread(() -> recoverFromCrash());
            }
        });

        session.setNavigationDelegate(new GeckoSession.NavigationDelegate() {
            @Override
            public void onCanGoBack(GeckoSession current, boolean value) {
                canGoBack = value;
            }
        });

        session.setProgressDelegate(new GeckoSession.ProgressDelegate() {
            @Override
            public void onPageStart(GeckoSession current, String url) {
                runOnUiThread(() -> {
                    if (progress != null) {
                        progress.setVisibility(View.VISIBLE);
                        progress.setIndeterminate(true);
                    }
                });
            }

            @Override
            public void onPageStop(GeckoSession current, boolean success) {
                runOnUiThread(() -> {
                    if (progress != null) progress.setVisibility(View.GONE);
                });
            }

            @Override
            public void onProgressChange(GeckoSession current, int value) {
                runOnUiThread(() -> {
                    if (progress != null) {
                        progress.setIndeterminate(false);
                        progress.setProgress(value);
                    }
                });
            }
        });

        session.open(runtime);
        browserView.setSession(session);
        session.setActive(true);
        session.setFocused(true);
        session.loadUri(HOME_URL);
    }

    private void recoverFromCrash() {
        if (isFinishing() || isDestroyed()) return;
        try {
            canGoBack = false;
            openSession();
        } catch (RuntimeException | LinkageError error) {
            Log.e(TAG, "Could not recover GeckoSession", error);
            showError("Встроенный браузер аварийно завершил работу. Нажми «Повторить».");
        }
    }

    private void showError(String message) {
        if (root == null) {
            root = new FrameLayout(this);
            root.setBackgroundColor(Color.BLACK);
            setContentView(root);
        }
        root.removeAllViews();

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER);
        panel.setPadding(dp(24), dp(28), dp(24), dp(28));

        TextView title = new TextView(this);
        title.setText("DeepSeek не запустился");
        title.setTextColor(Color.WHITE);
        title.setTextSize(18);
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, android.graphics.Typeface.BOLD);

        errorText = new TextView(this);
        errorText.setText(message);
        errorText.setTextColor(Color.LTGRAY);
        errorText.setTextSize(13);
        errorText.setGravity(Gravity.CENTER);
        errorText.setPadding(0, dp(12), 0, dp(18));

        Button retry = new Button(this);
        retry.setText("Повторить");
        retry.setOnClickListener(v -> {
            root.removeAllViews();
            buildLayout();
            try {
                ensureRuntime();
                openSession();
            } catch (RuntimeException | LinkageError error) {
                Log.e(TAG, "GeckoView retry failed", error);
                showError("Не удалось запустить встроенный браузер. Попробуй перезагрузить часы.");
            }
        });

        panel.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        panel.addView(errorText, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        panel.addView(retry, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(panel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        // Let GeckoView receive rotary encoder events so its page can scroll naturally.
        if (event.getAction() == MotionEvent.ACTION_SCROLL
                && event.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER)) {
            return super.dispatchGenericMotionEvent(event);
        }
        return super.dispatchGenericMotionEvent(event);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (session != null && session.isOpen()) {
            session.setActive(true);
            session.setFocused(true);
        }
    }

    @Override
    protected void onPause() {
        if (session != null && session.isOpen()) {
            session.setFocused(false);
            session.setActive(false);
        }
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (session != null && session.isOpen() && canGoBack) {
            session.goBack();
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        if (session != null) {
            try {
                session.setActive(false);
                session.close();
            } catch (RuntimeException error) {
                Log.w(TAG, "Session cleanup failed", error);
            }
            session = null;
        }
        super.onDestroy();
    }
}
