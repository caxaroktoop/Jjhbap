package app.lovecyuza;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.webkit.WebViewAssetLoader;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final String HOST = "appassets.androidplatform.net";

    private static final String MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";

    private WebView web;
    private FrameLayout root;
    private LinearLayout signupPane;
    private WebView signupWeb;
    private TextView signupTitle;
    private String claimName = "";
    private final ExecutorService pool = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }

        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .setDomain(HOST)
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web = new WebView(this);
        root = new FrameLayout(this);
        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        web.addJavascriptInterface(new Bridge(), "LovecAndroid");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (HOST.equals(uri.getHost())) {
                    return false;
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (ActivityNotFoundException ignored) {
                }
                return true;
            }
        });

        if (savedInstanceState == null) {
            web.loadUrl("https://" + HOST + "/assets/index.html");
        } else {
            web.restoreState(savedInstanceState);
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void copyClaim() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("username", claimName));
            Toast.makeText(this, "Скопировано: " + claimName, Toast.LENGTH_SHORT).show();
        }
    }

    /** Окно регистрации TikTok внутри приложения. Данные и подтверждения вводишь ты сам. */
    private void showSignup(String plat, String name) {
        claimName = name;
        boolean ig = "ig".equals(plat);
        if (signupPane == null) {
            signupPane = new LinearLayout(this);
            signupPane.setOrientation(LinearLayout.VERTICAL);
            signupPane.setBackgroundColor(Color.parseColor("#14101A"));

            LinearLayout bar = new LinearLayout(this);
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setPadding(dp(12), dp(8), dp(8), dp(8));

            signupTitle = new TextView(this);
            signupTitle.setTextColor(Color.WHITE);
            signupTitle.setTextSize(15);
            bar.addView(signupTitle, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            Button copy = new Button(this);
            copy.setText("Копировать");
            copy.setAllCaps(false);
            copy.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    copyClaim();
                }
            });
            bar.addView(copy);

            Button close = new Button(this);
            close.setText("Закрыть");
            close.setAllCaps(false);
            close.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    hideSignup();
                }
            });
            bar.addView(close);

            signupPane.addView(bar, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            TextView hint = new TextView(this);
            hint.setTag("hint");
            hint.setTextColor(Color.parseColor("#A79EB5"));
            hint.setTextSize(13);
            hint.setPadding(dp(12), 0, dp(12), dp(8));
            hint.setText("Зарегистрируйся как обычно. Потом открой Профиль > Изменить профиль > "
                    + "Имя пользователя и вставь скопированный юз.");
            signupPane.addView(hint);

            signupWeb = new WebView(this);
            WebSettings ws = signupWeb.getSettings();
            ws.setJavaScriptEnabled(true);
            ws.setDomStorageEnabled(true);
            ws.setUserAgentString(MOBILE_UA);
            CookieManager.getInstance().setAcceptCookie(true);
            CookieManager.getInstance().setAcceptThirdPartyCookies(signupWeb, true);
            signupWeb.setWebViewClient(new WebViewClient());
            signupPane.addView(signupWeb, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

            root.addView(signupPane, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        signupTitle.setText("Юз: @" + name + (ig ? " (Instagram)" : " (TikTok)"));
        TextView hintView = signupPane.findViewWithTag("hint");
        if (hintView != null) {
            hintView.setText(ig
                    ? "Зарегистрируйся как обычно. Потом открой Профиль > Редактировать профиль > "
                    + "Имя пользователя и вставь скопированный юз."
                    : "Зарегистрируйся как обычно. Потом открой Профиль > Изменить профиль > "
                    + "Имя пользователя и вставь скопированный юз.");
        }
        copyClaim();
        signupPane.setVisibility(View.VISIBLE);
        signupWeb.loadUrl(ig ? "https://www.instagram.com/accounts/emailsignup/" : "https://www.tiktok.com/signup");
    }

    private void hideSignup() {
        if (signupPane != null) {
            signupPane.setVisibility(View.GONE);
            signupWeb.loadUrl("about:blank");
        }
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(WatchWorker.PREFS, Context.MODE_PRIVATE);
    }

    /** Оставляет только корректные юзы без повторов, не больше 20. */
    private static JSONArray clean(String json) {
        JSONArray out = new JSONArray();
        try {
            JSONArray in = new JSONArray(json);
            for (int i = 0; i < in.length() && out.length() < 20; i++) {
                String n = in.optString(i, "");
                if (n.matches("(?:(?:tt|ig):)?[a-z0-9_.]{2,30}") && !n.endsWith(".") && !n.contains("..")) {
                    boolean dup = false;
                    for (int j = 0; j < out.length(); j++) {
                        if (n.equals(out.optString(j))) {
                            dup = true;
                        }
                    }
                    if (!dup) {
                        out.put(n);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    /** Записи слежки хранятся как "платформа:имя". Старые записи без платформы считаются TikTok. */
    private static String normEntry(String e) {
        return e != null && e.contains(":") ? e : "tt:" + e;
    }

    /** Мост для страницы. */
    private class Bridge {
        @JavascriptInterface
        public void check(final String plat, final String name) {
            pool.execute(new Runnable() {
                @Override
                public void run() {
                    final String result = Prober.probe(plat, name);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (web != null) {
                                web.evaluateJavascript("window.__yuzResult("
                                        + JSONObject.quote(name) + ","
                                        + JSONObject.quote(result) + ")", null);
                            }
                        }
                    });
                }
            });
        }

        @JavascriptInterface
        public void claim(final String plat, final String name) {
            if (name == null || !name.matches("[a-z0-9_.]{2,30}")) {
                return;
            }
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    showSignup(plat, name);
                }
            });
        }

        @JavascriptInterface
        public String getWatch() {
            return prefs().getString("watch", "[]");
        }

        @JavascriptInterface
        public void setWatch(String json) {
            JSONArray list = clean(json);
            prefs().edit().putString("watch", list.toString()).apply();
            WatchWorker.schedule(MainActivity.this, list.length() > 0);
        }

        @JavascriptInterface
        public String getLog() {
            return prefs().getString("log", "");
        }

        @JavascriptInterface
        public String getFound() {
            return prefs().getString("found", "[]");
        }

        @JavascriptInterface
        public void removeFound(String name) {
            JSONArray old = clean(prefs().getString("found", "[]"));
            JSONArray out = new JSONArray();
            for (int i = 0; i < old.length(); i++) {
                if (!normEntry(old.optString(i)).equals(normEntry(name))) {
                    out.put(old.optString(i));
                }
            }
            prefs().edit().putString("found", out.toString()).apply();
        }

        @JavascriptInterface
        public void checkNow() {
            WatchWorker.runOnce(MainActivity.this);
        }

        @JavascriptInterface
        public void testNotify() {
            WatchWorker.notifyFree(MainActivity.this, "tt", "test");
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    @Override
    protected void onDestroy() {
        pool.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (signupPane != null && signupPane.getVisibility() == View.VISIBLE) {
            if (signupWeb.canGoBack()) {
                signupWeb.goBack();
            } else {
                hideSignup();
            }
            return;
        }
        if (web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
