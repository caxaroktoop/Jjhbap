package app.lovecyuza;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** Проверка юзернейма на странице TikTok. */
public final class Prober {

    private static final String UA =
            "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 "
                    + "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";

    private Prober() {
    }

    /** Возвращает "free", "taken" или "unknown". */
    public static String probe(String name) {
        return probeDetail(name)[0];
    }

    /** Возвращает {результат, пояснение для журнала}. */
    public static String[] probeDetail(String name) {
        if (name == null || !name.matches("[a-z0-9_.]{2,24}")) {
            return new String[]{"unknown", "некорректное имя"};
        }
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL("https://www.tiktok.com/@" + name).openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);
            conn.setRequestProperty("User-Agent", UA);
            conn.setRequestProperty("Accept-Language", "en-US,en;q=0.9");
            conn.setRequestProperty("Accept", "text/html,application/xhtml+xml");

            int code = conn.getResponseCode();
            InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            String body = in == null ? "" : readLimited(in, 900000);
            String low = body.toLowerCase(Locale.ROOT);

            int idx = low.indexOf("\"webapp.user-detail\"");
            String seg = idx >= 0 ? low.substring(idx, Math.min(low.length(), idx + 400)) : "";

            if (low.contains("\"uniqueid\":\"" + name + "\"")
                    || seg.contains("\"statuscode\":0")) {
                return new String[]{"taken", "аккаунт найден, http " + code};
            }
            if (seg.contains("\"statuscode\":10221") || seg.contains("user_not_exist")) {
                return new String[]{"free", "аккаунт не найден, http " + code};
            }
            String why = idx >= 0
                    ? "непонятный ответ TikTok, http " + code + ", " + seg.substring(0, Math.min(seg.length(), 60))
                    : "TikTok не отдал данные профиля (возможно блокировка), http " + code
                    + ", размер " + body.length();
            return new String[]{"unknown", why};
        } catch (Exception e) {
            return new String[]{"unknown", "нет связи: " + e.getClass().getSimpleName()};
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private static String readLimited(InputStream in, int limit) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        try {
            while ((n = in.read(buf)) != -1 && out.size() < limit) {
                out.write(buf, 0, n);
            }
        } finally {
            in.close();
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
