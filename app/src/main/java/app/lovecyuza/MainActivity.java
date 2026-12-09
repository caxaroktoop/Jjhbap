package app.lovecyuza;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.webkit.WebViewAssetLoader;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final String HOST = "appassets.androidplatform.net";

    private WebView web;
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
        setContentView(web);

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
                if (n.matches("[a-z0-9_.]{2,24}") && !n.endsWith(".") && !n.contains("..")) {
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

    /** Мост для страницы. */
    private class Bridge {
        @JavascriptInterface
        public void check(final String name) {
            pool.execute(new Runnable() {
                @Override
                public void run() {
                    final String result = Prober.probe(name);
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
        public String getFound() {
            return prefs().getString("found", "[]");
        }

        @JavascriptInterface
        public void removeFound(String name) {
            JSONArray old = clean(prefs().getString("found", "[]"));
            JSONArray out = new JSONArray();
            for (int i = 0; i < old.length(); i++) {
                if (!old.optString(i).equals(name)) {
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
            WatchWorker.notifyFree(MainActivity.this, "test");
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
        if (web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
