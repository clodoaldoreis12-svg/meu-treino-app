package br.meutreino.app;

import android.app.Activity;
import android.app.NotificationManager;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.view.Window;
import android.view.WindowManager;
import android.view.WindowInsetsController;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Funções que a página chama como window.Android.* */
public class Bridge {
    private final Context ctx;
    private final Activity act;

    Bridge(Activity a) { act = a; ctx = a.getApplicationContext(); }

    /** Salva um arquivo (conteúdo em base64) na pasta Downloads. Retorna "ok" ou a mensagem de erro. */
    @JavascriptInterface
    public String saveFile(String name, String mime, String b64) {
        try {
            byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, mime == null || mime.isEmpty() ? "application/octet-stream" : mime);
            ContentResolver r = ctx.getContentResolver();
            Uri uri = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (uri == null) return "Não foi possível criar o arquivo";
            try (OutputStream os = r.openOutputStream(uri)) {
                if (os == null) return "Não foi possível gravar o arquivo";
                os.write(bytes);
            }
            return "ok";
        } catch (Exception e) {
            return String.valueOf(e.getMessage());
        }
    }

    /** Recebe o resumo do dia (JSON) e atualiza o widget da tela inicial. */
    @JavascriptInterface
    public void widget(String json) {
        prefs().edit().putString("widget", json == null ? "{}" : json).apply();
        try { Widget.updateAll(ctx); } catch (Exception ignored) { }
    }

    /** Mantém a tela acesa (on = "1") enquanto há um treino em andamento. */
    @JavascriptInterface
    public void keep(String on) {
        act.runOnUiThread(() -> {
            try {
                if ("1".equals(on)) act.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else act.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            } catch (Exception ignored) { }
        });
    }

    /** Pinta as barras do sistema com as cores do tema: top = barra de status, bottom = barra de navegação. */
    @JavascriptInterface
    public void bar(String top, String bottom, String lightBottom) {
        act.runOnUiThread(() -> {
            try {
                Window w = act.getWindow();
                w.setStatusBarColor(Color.parseColor(top));
                w.setNavigationBarColor(Color.parseColor(bottom));
                boolean light = "1".equals(lightBottom);
                if (Build.VERSION.SDK_INT >= 30) {
                    WindowInsetsController c = w.getInsetsController();
                    if (c != null) {
                        c.setSystemBarsAppearance(0, WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS);
                        c.setSystemBarsAppearance(light ? WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS : 0,
                                WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
                    }
                } else {
                    w.getDecorView().setSystemUiVisibility(light ? 0x10 : 0);
                }
            } catch (Exception ignored) { }
        });
    }

    private SharedPreferences prefs() { return ctx.getSharedPreferences(AlarmReceiver.PREFS, Context.MODE_PRIVATE); }

    @JavascriptInterface
    public String ok() { return "1"; }

    /** Agenda o aviso de fim de descanso para o instante endMs (milissegundos). */
    @JavascriptInterface
    public void rest(String endMs) {
        try { AlarmReceiver.at(ctx, Long.parseLong(endMs), AlarmReceiver.REST, 1); } catch (Exception ignored) { }
    }

    @JavascriptInterface
    public void norest() {
        AlarmReceiver.cancel(ctx, AlarmReceiver.REST, 1);
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(1);
    }

    /** Lembrete diário: atMs é o próximo disparo; on = "1" liga. */
    @JavascriptInterface
    public void remind(String atMs, String on) {
        try {
            long at = Long.parseLong(atMs);
            boolean enabled = "1".equals(on);
            prefs().edit().putLong("at", at).putBoolean("on", enabled).apply();
            if (enabled) AlarmReceiver.at(ctx, at, AlarmReceiver.REMIND, 2);
            else AlarmReceiver.cancel(ctx, AlarmReceiver.REMIND, 2);
        } catch (Exception ignored) { }
    }

    /** Data (AAAA-MM-DD) do último dia com treino registrado. */
    @JavascriptInterface
    public void trained(String ymd) { prefs().edit().putString("trained", ymd == null ? "" : ymd).apply(); }

    /** Salva um arquivo de texto na pasta Downloads. Retorna "ok" ou a mensagem de erro. */
    @JavascriptInterface
    public String save(String name, String text) {
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            v.put(MediaStore.MediaColumns.MIME_TYPE, "application/json");
            ContentResolver r = ctx.getContentResolver();
            Uri uri = r.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (uri == null) return "Não foi possível criar o arquivo";
            try (OutputStream os = r.openOutputStream(uri)) {
                if (os == null) return "Não foi possível gravar o arquivo";
                os.write(text.getBytes(StandardCharsets.UTF_8));
            }
            return "ok";
        } catch (Exception e) {
            return String.valueOf(e.getMessage());
        }
    }
}
