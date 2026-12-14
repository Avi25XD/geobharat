package __APP_ID__;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.widget.RemoteViews;
import java.util.Calendar;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Home-screen widget: re-asks the questions you got wrong (the app pushes them as "gb_rev"). */
public class RevisionWidgetProvider extends AppWidgetProvider {
    private static final String ACTION_ANSWER = "__APP_ID__.REV_ANSWER";
    private static final String ACTION_NEXT = "__APP_ID__.REV_NEXT";
    private static final String PREFS = "geobharat_widget";
    private static final int[] OPT_IDS = {R.id.quiz_o0, R.id.quiz_o1, R.id.quiz_o2, R.id.quiz_o3};

    @Override
    public void onUpdate(Context ctx, AppWidgetManager mgr, int[] ids) {
        for (int id : ids) update(ctx, mgr, id);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context ctx, AppWidgetManager mgr, int id, android.os.Bundle opts) {
        update(ctx, mgr, id);
    }

    @Override
    public void onReceive(Context ctx, Intent intent) {
        super.onReceive(ctx, intent);
        String a = intent.getAction();
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (ACTION_ANSWER.equals(a)) {
            p.edit().putInt("rev_pick", intent.getIntExtra("opt", -1)).apply();
        } else if (ACTION_NEXT.equals(a)) {
            p.edit().putInt("rev_idx", p.getInt("rev_idx", 0) + 1).putInt("rev_pick", -1).apply();
        } else {
            return;
        }
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, RevisionWidgetProvider.class));
        for (int id : ids) update(ctx, mgr, id);
    }

    private static boolean hindi() {
        return "hi".equals(Locale.getDefault().getLanguage());
    }

    private static void update(Context ctx, AppWidgetManager mgr, int id) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        SharedPreferences app = ctx.getSharedPreferences("CapacitorStorage", Context.MODE_PRIVATE);
        boolean hi = hindi();
        int off = hi ? 1 : 0;

        Calendar c = Calendar.getInstance();
        String today = c.get(Calendar.YEAR) + "-" + c.get(Calendar.DAY_OF_YEAR);
        if (!today.equals(p.getString("rev_day", ""))) {
            p.edit().putString("rev_day", today).putInt("rev_idx", 0).putInt("rev_pick", -1).apply();
        }

        JSONArray list = null;
        try { list = new JSONArray(app.getString("gb_rev", "[]")); } catch (Exception e) { list = new JSONArray(); }

        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_quiz);
        v.setTextViewText(R.id.quiz_title, hi ? "GEOBHARAT · दोहराइए" : "GEOBHARAT · REVISE");

        Intent open = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
        PendingIntent openPi = PendingIntent.getActivity(ctx, 41, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.quiz_title, openPi);

        if (list.length() == 0) {
            v.setTextViewText(R.id.quiz_q, hi ? "दोहराने के लिए कोई प्रश्न नहीं।" : "Nothing to revise right now.");
            for (int oid : OPT_IDS) v.setViewVisibility(oid, View.GONE);
            v.setTextViewText(R.id.quiz_result, hi ? "क्विज़ खेलिए; गलत प्रश्न यहाँ दोहराने के लिए आएँगे।" : "Play a quiz. Questions you miss will show up here.");
            v.setOnClickPendingIntent(R.id.quiz_result, openPi);
            mgr.updateAppWidget(id, v);
            return;
        }

        int index = p.getInt("rev_idx", 0) % list.length();
        int pick = p.getInt("rev_pick", -1);
        String q = "";
        String[] opts = new String[4];
        int answer = 0;
        String fact = "";
        try {
            JSONObject o = list.getJSONObject(index);
            q = o.getJSONArray("q").getString(off);
            JSONArray oo = o.getJSONArray("o").getJSONArray(off);
            for (int i = 0; i < 4; i++) opts[i] = oo.optString(i, "");
            answer = o.optInt("a", 0);
            JSONArray f = o.optJSONArray("f");
            if (f != null) fact = f.optString(off, "");
        } catch (Exception e) {
            q = hi ? "प्रश्न लोड नहीं हो सका" : "Could not load the question";
        }

        v.setTextViewText(R.id.quiz_q, q);
        for (int i = 0; i < 4; i++) {
            v.setViewVisibility(OPT_IDS[i], opts[i] == null || opts[i].length() == 0 ? View.GONE : View.VISIBLE);
            String label = (char) ('A' + i) + ".  " + opts[i];
            if (pick >= 0 && i == answer) label = "✓  " + opts[i];
            else if (pick == i) label = "✗  " + opts[i];
            v.setTextViewText(OPT_IDS[i], label);
            Intent in = new Intent(ctx, RevisionWidgetProvider.class).setAction(ACTION_ANSWER).putExtra("opt", i);
            PendingIntent pi = PendingIntent.getBroadcast(ctx, 50 + i, in, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            v.setOnClickPendingIntent(OPT_IDS[i], pi);
        }
        String result;
        if (pick < 0) result = hi ? "एक विकल्प चुनिए" : "Tap an answer";
        else if (pick == answer) result = (hi ? "सही! " : "Correct! ") + fact;
        else result = (hi ? "गलत। " : "Not quite. ") + fact;
        v.setTextViewText(R.id.quiz_result, result);

        Intent next = new Intent(ctx, RevisionWidgetProvider.class).setAction(ACTION_NEXT);
        PendingIntent nextPi = PendingIntent.getBroadcast(ctx, 60, next, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.quiz_next, nextPi);

        mgr.updateAppWidget(id, v);
    }
}
