package __APP_ID__;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Home-screen widget: top current-affairs headlines of the newest day.
 * On every widget refresh it downloads www/ca/ca.json from the published site itself, so it stays fresh
 * without opening the app. If that fails it falls back to what the app last wrote (Capacitor Preferences).
 */
public class NewsWidgetProvider extends AppWidgetProvider {
    private static final String CA_URL = "https://avi25xd.github.io/geobharat/ca/ca.json";
    private static final String PREFS = "geobharat_widget";

    @Override
    public void onReceive(final Context ctx, final Intent intent) {
        if (AppWidgetManager.ACTION_APPWIDGET_UPDATE.equals(intent.getAction())) {
            final PendingResult pr = goAsync();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try { fetchNews(ctx); } catch (Throwable t) { /* offline: keep the old headlines */ }
                    try {
                        AppWidgetManager m = AppWidgetManager.getInstance(ctx);
                        int[] ids = m.getAppWidgetIds(new ComponentName(ctx, NewsWidgetProvider.class));
                        for (int id : ids) update(ctx, m, id);
                    } catch (Throwable t) { /* ignore */ }
                    pr.finish();
                }
            }).start();
            return;
        }
        super.onReceive(ctx, intent);
    }

    /** Downloads ca.json, keeps up to 3 headlines of the newest day and stores them for the widget. */
    private static void fetchNews(Context ctx) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(CA_URL + "?t=" + (System.currentTimeMillis() / 600000L)).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setUseCaches(false);
        if (c.getResponseCode() != 200) return;
        InputStream in = c.getInputStream();
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n, total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > 2000000) return;
            bo.write(buf, 0, n);
        }
        in.close();
        JSONArray items = new JSONObject(bo.toString("UTF-8")).getJSONArray("items");
        String latest = "";
        for (int i = 0; i < items.length(); i++) {
            String d = items.getJSONObject(i).optString("d", "");
            if (d.compareTo(latest) > 0) latest = d;
        }
        JSONArray out = new JSONArray();
        for (int i = 0; i < items.length() && out.length() < 3; i++) {
            JSONObject it = items.getJSONObject(i);
            if (!latest.equals(it.optString("d", ""))) continue;
            JSONObject o = new JSONObject();
            o.put("t", it.getJSONArray("t"));
            out.put(o);
        }
        if (out.length() > 0) {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("news_web", out.toString()).apply();
        }
    }

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) update(ctx, mgr, id);
    }

    private static String title(JSONArray arr, int i, int lang) {
        try {
            JSONObject o = arr.getJSONObject(i);
            return o.getJSONArray("t").getString(lang);
        } catch (Exception e) {
            return "";
        }
    }

    private static void update(Context ctx, AppWidgetManager mgr, int id) {
        SharedPreferences p = ctx.getSharedPreferences("CapacitorStorage", Context.MODE_PRIVATE);
        boolean hi = "hi".equals(Locale.getDefault().getLanguage());
        int lang = hi ? 1 : 0;
        JSONArray arr = new JSONArray();
        try { arr = new JSONArray(p.getString("gb_news", "[]")); } catch (Exception e) { /* no data yet */ }
        try {
            JSONArray web = new JSONArray(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("news_web", "[]"));
            if (web.length() > 0) arr = web;
        } catch (Exception e) { /* keep the app's copy */ }

        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_news);
        String h1 = title(arr, 0, lang), h2 = title(arr, 1, lang), h3 = title(arr, 2, lang);
        if (h1.isEmpty()) {
            h1 = hi ? "समाचार टैब खोलें, आज की खबरें यहाँ दिखेंगी" : "Open the News tab once and today's stories will show here";
        }
        v.setTextViewText(R.id.news_1, h1);
        v.setTextViewText(R.id.news_2, h2.isEmpty() ? "" : "• " + h2);
        v.setTextViewText(R.id.news_3, h3.isEmpty() ? "" : "• " + h3);

        Intent open = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
        PendingIntent openPi = PendingIntent.getActivity(ctx, 50, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.news_root, openPi);
        mgr.updateAppWidget(id, v);
    }
}
