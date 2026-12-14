package __APP_ID__;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import org.json.JSONObject;

/** Home-screen widget: current streak and how many questions are due for revision. Data is written by the app (Capacitor Preferences). */
public class StreakWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) update(ctx, mgr, id);
    }

    private static String day(int addDays) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, addDays);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
    }

    private static void update(Context ctx, AppWidgetManager mgr, int id) {
        SharedPreferences p = ctx.getSharedPreferences("CapacitorStorage", Context.MODE_PRIVATE);
        int count = 0;
        boolean today = false;
        boolean frozen = false;
        try {
            JSONObject o = new JSONObject(p.getString("gb_streak", "{}"));
            String last = o.optString("last", "");
            if (last.equals(day(0))) { count = o.optInt("count", 0); today = true; }
            else if (last.equals(day(-1))) { count = o.optInt("count", 0); }
            else if (last.equals(day(-2)) && o.optInt("fz", 0) == 1) { count = o.optInt("count", 0); frozen = true; }
        } catch (Exception e) { /* no data yet */ }
        int due = 0;
        try { due = Integer.parseInt(p.getString("gb_due", "0")); } catch (Exception e) { /* ignore */ }
        boolean hi = "hi".equals(Locale.getDefault().getLanguage());

        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_streak);
        v.setTextViewText(R.id.streak_num, String.valueOf(count));
        v.setTextViewText(R.id.streak_label, hi ? "दिन की लय" : (count == 1 ? "day streak" : "day streak"));
        String line;
        if (count == 0) line = hi ? "आज एक क्विज़ खेलकर लय शुरू करें" : "Play one quiz today to start a streak";
        else if (frozen) line = hi ? "❄ आज खेलें, फ़्रीज़ आपकी लय बचा लेगा" : "❄ Play today and your freeze saves the streak";
        else if (!today) line = hi ? "लय बनाए रखने के लिए आज खेलें!" : "Play today to keep your streak alive!";
        else line = hi ? "आज का लक्ष्य पूरा ✓" : "Today's goal done ✓";
        v.setTextViewText(R.id.streak_line, line);
        v.setTextViewText(R.id.streak_due, due > 0 ? (hi ? due + " प्रश्न दोहराने हैं" : due + " to revise today") : (hi ? "दोहराने को कुछ नहीं" : "Nothing to revise"));

        Intent open = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
        PendingIntent openPi = PendingIntent.getActivity(ctx, 40, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.streak_root, openPi);
        mgr.updateAppWidget(id, v);
    }
}
