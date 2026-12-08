package br.meutreino.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Recebe os alarmes do descanso e do lembrete diário e mostra as notificações. */
public class AlarmReceiver extends BroadcastReceiver {
    static final String PREFS = "meutreino";
    static final String REST = "br.meutreino.app.REST";
    static final String REMIND = "br.meutreino.app.REMIND";
    private static final long DAY = 24L * 60 * 60 * 1000;

    static void channels(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        NotificationChannel rest = new NotificationChannel("rest", "Fim do descanso", NotificationManager.IMPORTANCE_HIGH);
        rest.setDescription("Avisa quando o descanso entre as séries termina");
        rest.enableVibration(true);
        rest.setVibrationPattern(new long[]{0, 400, 150, 400, 150, 400});
        nm.createNotificationChannel(rest);
        NotificationChannel rem = new NotificationChannel("remind", "Lembrete de treino", NotificationManager.IMPORTANCE_HIGH);
        rem.setDescription("Avisa no horário escolhido se você ainda não treinou");
        nm.createNotificationChannel(rem);
    }

    private static PendingIntent pi(Context c, String action, int code) {
        Intent i = new Intent(c, AlarmReceiver.class).setAction(action);
        return PendingIntent.getBroadcast(c, code, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void at(Context c, long when, String action, int code) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent p = pi(c, action, code);
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
        }
    }

    static void cancel(Context c, String action, int code) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(pi(c, action, code));
    }

    private static void notify(Context c, String channel, int id, String title, String text) {
        channels(c);
        Intent open = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent content = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(c, channel)
                .setSmallIcon(R.drawable.ic_stat)
                .setColor(0xFF0B2A5B)
                .setContentTitle(title)
                .setContentText(text)
                .setAutoCancel(true)
                .setCategory(channel.equals("rest") ? Notification.CATEGORY_ALARM : Notification.CATEGORY_REMINDER)
                .setContentIntent(content)
                .build();
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        try { if (nm != null) nm.notify(id, n); } catch (SecurityException ignored) { }
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        String action = intent.getAction();
        if (action == null) return;
        if (REST.equals(action)) {
            notify(c, "rest", 1, "Descanso terminado", "Hora da próxima série.");
            return;
        }
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!p.getBoolean("on", false)) return;
        long at = p.getLong("at", 0);
        if (at <= 0) return;
        if (REMIND.equals(action)) {
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            if (!today.equals(p.getString("trained", ""))) {
                notify(c, "remind", 2, "Você ainda não treinou hoje", "Bora registrar um treino ou atividade?");
            }
        }
        long now = System.currentTimeMillis();
        while (at <= now) at += DAY;
        p.edit().putLong("at", at).apply();
        at(c, at, REMIND, 2);
    }
}
