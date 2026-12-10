package __APP_ID__;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;
import java.util.Calendar;
import java.util.Locale;

/** Home-screen widget: a multiple-choice question you can answer without opening the app. */
public class QuizWidgetProvider extends AppWidgetProvider {
    private static final String ACTION_ANSWER = "__APP_ID__.QUIZ_ANSWER";
    private static final String ACTION_NEXT = "__APP_ID__.QUIZ_NEXT";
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
            p.edit().putInt("quiz_pick", intent.getIntExtra("opt", -1)).apply();
        } else if (ACTION_NEXT.equals(a)) {
            p.edit().putInt("quiz_skip", p.getInt("quiz_skip", 0) + 1).putInt("quiz_pick", -1).apply();
        } else {
            return;
        }
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(ctx, QuizWidgetProvider.class));
        for (int id : ids) update(ctx, mgr, id);
    }

    private static boolean hindi() {
        return "hi".equals(Locale.getDefault().getLanguage());
    }

    private static void update(Context ctx, AppWidgetManager mgr, int id) {
        SharedPreferences p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        Calendar c = Calendar.getInstance();
        String today = c.get(Calendar.YEAR) + "-" + c.get(Calendar.DAY_OF_YEAR);
        if (!today.equals(p.getString("quiz_day", ""))) {
            p.edit().putString("quiz_day", today).putInt("quiz_skip", 0).putInt("quiz_pick", -1).apply();
        }
        int n = QuizBank.Q.length;
        int index = (c.get(Calendar.YEAR) * 366 + c.get(Calendar.DAY_OF_YEAR) * 7 + p.getInt("quiz_skip", 0)) % n;
        if (index < 0) index += n;
        String[] q = QuizBank.Q[index];
        boolean hi = hindi();
        int off = hi ? 1 : 0;
        int answer = Integer.parseInt(q[10]);
        int pick = p.getInt("quiz_pick", -1);

        RemoteViews v = new RemoteViews(ctx.getPackageName(), R.layout.widget_quiz);
        v.setTextViewText(R.id.quiz_q, q[off]);
        for (int i = 0; i < 4; i++) {
            String label = (char) ('A' + i) + ".  " + q[2 + off * 4 + i];
            if (pick >= 0 && i == answer) label = "✓  " + q[2 + off * 4 + i];
            else if (pick == i) label = "✗  " + q[2 + off * 4 + i];
            v.setTextViewText(OPT_IDS[i], label);
            Intent in = new Intent(ctx, QuizWidgetProvider.class).setAction(ACTION_ANSWER).putExtra("opt", i);
            PendingIntent pi = PendingIntent.getBroadcast(ctx, 20 + i, in, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            v.setOnClickPendingIntent(OPT_IDS[i], pi);
        }
        String result;
        if (pick < 0) result = hi ? "एक विकल्प चुनिए" : "Tap an answer";
        else if (pick == answer) result = (hi ? "सही! " : "Correct! ") + q[11 + off];
        else result = (hi ? "गलत। " : "Not quite. ") + q[11 + off];
        v.setTextViewText(R.id.quiz_result, result);

        Intent next = new Intent(ctx, QuizWidgetProvider.class).setAction(ACTION_NEXT);
        PendingIntent nextPi = PendingIntent.getBroadcast(ctx, 30, next, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.quiz_next, nextPi);

        Intent open = ctx.getPackageManager().getLaunchIntentForPackage(ctx.getPackageName());
        PendingIntent openPi = PendingIntent.getActivity(ctx, 31, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.quiz_title, openPi);

        mgr.updateAppWidget(id, v);
    }
}
