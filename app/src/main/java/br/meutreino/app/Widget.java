package br.meutreino.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import org.json.JSONObject;

/** Widget da tela inicial: calorias do dia, tempo de treino e próximo treino. */
public class Widget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) m.updateAppWidget(id, views(c));
    }

    static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, Widget.class));
        if (ids != null) for (int id : ids) m.updateAppWidget(id, views(c));
    }

    private static RemoteViews views(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        JSONObject o;
        try {
            o = new JSONObject(c.getSharedPreferences(AlarmReceiver.PREFS, Context.MODE_PRIVATE).getString("widget", "{}"));
        } catch (Exception e) {
            o = new JSONObject();
        }
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        boolean fresh = today.equals(o.optString("dt", ""));
        String name = o.optString("nm", "");
        v.setTextViewText(R.id.w_title, name.isEmpty() ? "Reisfit" : "Reisfit · " + name);
        int kc = fresh ? o.optInt("kc", 0) : 0, kg = o.optInt("kg", 0);
        v.setTextViewText(R.id.w_kcal, kg > 0 ? kc + " / " + kg + " kcal" : "Abra o app para começar");
        v.setProgressBar(R.id.w_bar, Math.max(1, kg), Math.max(0, Math.min(kc, kg)), false);
        v.setTextViewText(R.id.w_train, fresh ? "Treino hoje " + o.optString("td", "0 min") + " · semana " + o.optString("wk", "0 min") : "Abra o app para atualizar o dia");
        v.setTextViewText(R.id.w_next, fresh ? o.optString("nx", "") : "");
        v.setTextViewText(R.id.w_rec, fresh ? o.optString("rc", "") : "");
        Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(c, 3, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return v;
    }
}
