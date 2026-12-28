package com.piyan.sicnorpthird;

import android.app.Notification;
import java.util.Date;
import java.text.SimpleDateFormat;
import androidx.core.app.NotificationManagerCompat;
import android.graphics.drawable.Drawable;
import android.graphics.Canvas;
import android.graphics.Shader;
import android.graphics.Paint;
import android.graphics.BitmapShader;
import android.graphics.Bitmap;
import android.content.SharedPreferences;
import android.content.Context;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.os.Parcelable;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.widget.RemoteViews;
import androidx.core.app.NotificationCompat;
import java.util.Locale;

public class SicnorpNotificationListener extends NotificationListenerService {

    static final int NOTIF_ID = 1001;
    private static final String CHANNEL_ID = "sicnorp_calls_v2";

    // Çalan aramanın bilgileri (arama ekranı buradan okur)
    static String callKey;
    static String caller;
    static String info;
    static String appName;
    static PendingIntent answerIntent;
    static PendingIntent declineIntent;
    static Bitmap photo;
    static boolean connected;

    private static void createChannel(Context c) {
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "Sicnorp aramaları", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Sicnorp arama bildirimleri");
        // Zil sesini asıl uygulama çaldığı için bu bildirim sessiz
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        c.getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }

    // Uygulama içindeki "test" düğmesi için sahte arama
    static void showTest(Context c) {
        callKey = "test";
        caller = "+90 5XX XXX XX XX";
        info = Dil.t(c, "Gelen sesli arama (test)", "Incoming voice call (test)");
        appName = "WhatsApp";
        photo = null;
        answerIntent = null;
        declineIntent = null;
        showSicnorpNotification(c);
        openCallScreen(c);
    }

    private void record(String line) {
        record(this, line);
    }

    private static void record(Context c, String line) {
        SharedPreferences p = c.getSharedPreferences("sicnorp_log", MODE_PRIVATE);
        String time = new SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new Date());
        String all = time + " " + line + "\n\n" + p.getString("log", "");
        if (all.length() > 3000) all = all.substring(0, 3000);
        p.edit().putString("log", all).apply();
    }

    // Büyük veya adresle gelen fotoğraf bildirimi bozmasın diye küçük kopya
    private Bitmap toBitmap(Icon icon) {
        if (icon == null) return null;
        try {
            Drawable d = icon.loadDrawable(this);
            if (d == null) return null;
            int size = 256;
            Bitmap square = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            d.setBounds(0, 0, size, size);
            d.draw(new Canvas(square));
            // Fotoğrafı yuvarlak kes
            Bitmap round = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setShader(new BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            new Canvas(round).drawCircle(size / 2f, size / 2f, size / 2f, paint);
            return round;
        } catch (RuntimeException e) {
            record("Fotoğraf okunamadı: " + e);
            return null;
        }
    }

    @Override
    public void onListenerConnected() {
        connected = true;
        // Servis yeniden başladıysa o an çalan aramayı kaçırma
        try {
            for (StatusBarNotification sbn : getActiveNotifications()) onNotificationPosted(sbn);
        } catch (RuntimeException e) {
            record("Aktif bildirimler okunamadı: " + e);
        }
    }

    @Override
    public void onListenerDisconnected() {
        connected = false;
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        String app = appNameOf(sbn.getPackageName());
        if (app == null) return;

        Notification n = sbn.getNotification();
        if (n == null) return;

        PendingIntent answer = fromExtras(n.extras, "android.answerIntent");
        PendingIntent decline = fromExtras(n.extras, "android.declineIntent");
        StringBuilder titles = new StringBuilder();

        if (n.actions != null) {
            for (Notification.Action a : n.actions) {
                if (a.title == null || a.actionIntent == null) continue;
                titles.append('[').append(a.title).append(']');
                String t = a.title.toString().toLowerCase(new Locale("tr"));
                String en = a.title.toString().toLowerCase(Locale.ROOT);
                if (t.contains("mesaj") || en.contains("message")) continue;
                if (answer == null && (t.contains("cevapla") || t.contains("yanıtla")
                        || t.contains("kabul")
                        || en.contains("answer") || en.contains("accept"))) {
                    answer = a.actionIntent;
                } else if (decline == null && (t.contains("reddet")
                        || en.contains("decline") || en.contains("reject"))) {
                    decline = a.actionIntent;
                }
            }
        }

        CharSequence title = n.extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = n.extras.getCharSequence(Notification.EXTRA_TEXT);
        String body = text == null ? "" : text.toString();
        String lower = body.toLowerCase(new Locale("tr"));

        boolean isCall = Notification.CATEGORY_CALL.equals(n.category);
        int callType = n.extras.getInt("android.callType", 0);
        // 1: gelen arama. Devam eden aramada cevaplama düğmesi olmaz.
        boolean incoming = callType == 1 || answer != null
                || (isCall && (lower.contains("gelen")
                || body.toLowerCase(Locale.ROOT).contains("incoming")));

        // Mesaj içerikleri kaydedilmez, sadece arama bildirimleri
        if (isCall || answer != null || decline != null) {
            record(app + " | kategori=" + n.category + " | tür=" + callType
                    + " | düğmeler=" + titles + " | cevapla=" + (answer != null)
                    + " | reddet=" + (decline != null) + " | gelen=" + incoming
                    + " | fotoğraf=" + (n.getLargeIcon() != null));
        }

        if (!incoming) {
            if (sbn.getKey().equals(callKey)) endCall();
            return;
        }

        // Aynı aramanın güncellemelerinde ekranı tekrar açma
        boolean newCall = !sbn.getKey().equals(callKey);
        callKey = sbn.getKey();
        caller = title == null ? "Bilinmeyen" : title.toString();
        info = body;
        appName = app;
        photo = toBitmap(n.getLargeIcon());
        answerIntent = answer;
        declineIntent = decline;
        // Düğme yoksa Cevapla asıl uygulamanın arama ekranını açar
        if (answerIntent == null) {
            answerIntent = n.fullScreenIntent != null ? n.fullScreenIntent : n.contentIntent;
        }

        showSicnorpNotification(this);
        if (newCall) openCallScreen(this);
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn.getKey().equals(callKey)) endCall();
    }

    private void endCall() {
        callKey = null;
        answerIntent = null;
        declineIntent = null;
        getSystemService(NotificationManager.class).cancel(NOTIF_ID);
        InCallUiActivity.close();
    }

    private PendingIntent fromExtras(Bundle extras, String key) {
        Parcelable p = extras.getParcelable(key);
        return p instanceof PendingIntent ? (PendingIntent) p : null;
    }

    private String appNameOf(String pkg) {
        switch (pkg) {
            case "com.whatsapp":
            case "com.whatsapp.w4b": return "WhatsApp";
            case "org.telegram.messenger": return "Telegram";
            case "com.instagram.android": return "Instagram";
            default: return null;
        }
    }

    private static PendingIntent openScreen(Context c, int code, String command) {
        Intent i = new Intent(c, InCallUiActivity.class);
        i.putExtra("command", command);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // Kilit açıkken Android tam ekran bildirimi açmaz, asıl uygulamanın bildirimi de
    // bizimkinin önüne geçebilir. "Üstte göster" izni varsa ekranı doğrudan aç.
    private static void openCallScreen(Context c) {
        if (!Settings.canDrawOverlays(c)) {
            record(c, "Ekran açılamadı: \"Diğer uygulamaların üzerinde göster\" izni yok");
            return;
        }
        Intent i = new Intent(c, InCallUiActivity.class);
        i.putExtra("command", "show");
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            c.startActivity(i);
            record(c, "Arama ekranı açma isteği gönderildi");
        } catch (RuntimeException e) {
            record(c, "Ekran açılamadı: " + e);
        }
    }

    private static void showSicnorpNotification(Context c) {
        createChannel(c);
        PendingIntent open = openScreen(c, 0, "show");

        RemoteViews buttons = new RemoteViews(c.getPackageName(), R.layout.notif_call);
        buttons.setTextViewText(R.id.nName, caller);
        buttons.setTextViewText(R.id.nReddet, Dil.t(c, "REDDET", "DECLINE"));
        buttons.setTextViewText(R.id.nCevapla, Dil.t(c, "CEVAPLA", "ANSWER"));
        buttons.setTextViewText(R.id.nInfo, info.isEmpty() ? appName : info);
        if (photo != null) buttons.setImageViewBitmap(R.id.nPhoto, photo);
        buttons.setOnClickPendingIntent(R.id.nReddet, openScreen(c, 1, "decline"));
        buttons.setOnClickPendingIntent(R.id.nSicnorp, openScreen(c, 2, "sicnorp"));
        buttons.setOnClickPendingIntent(R.id.nCevapla, openScreen(c, 3, "answer"));

        Notification notification = new NotificationCompat.Builder(c, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_phone_up)
                .setContentTitle(caller)
                .setContentText(Dil.t(c, "Sicnorp araması — dokun", "Sicnorp call — tap"))
                .setStyle(new NotificationCompat.DecoratedCustomViewStyle())
                .setCustomHeadsUpContentView(buttons)
                .setCustomBigContentView(buttons)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setFullScreenIntent(open, true)
                .setContentIntent(open)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setTimeoutAfter(60_000)
                .build();

        try {
            c.getSystemService(NotificationManager.class).notify(NOTIF_ID, notification);
            if (!NotificationManagerCompat.from(c).areNotificationsEnabled()) {
                record(c, "Sicnorp bildirimleri kapalı, bildirim gösterilemedi");
            }
        } catch (RuntimeException e) {
            record(c, "Bildirim gösterilemedi: " + e);
        }
    }
}