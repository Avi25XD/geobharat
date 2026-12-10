package __APP_ID__;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Home-screen widget: top current-affairs headlines. Data is written by the app (Capacitor Preferences). */
public class NewsWidgetProvider extends AppWidgetProvider {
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
