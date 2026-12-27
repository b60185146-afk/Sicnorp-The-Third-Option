package com.piyan.sicnorpthird;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.os.Parcelable;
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
    private static Icon photo;

    @Override
    public void onCreate() {
        super.onCreate();
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "Sicnorp aramaları", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Sicnorp arama bildirimleri");
        // Zil sesini asıl uygulama çaldığı için bu bildirim sessiz
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        String app = appNameOf(sbn.getPackageName());
        if (app == null) return;

        Notification n = sbn.getNotification();
        if (n == null || !Notification.CATEGORY_CALL.equals(n.category)) return;

        PendingIntent answer = fromExtras(n.extras, "android.answerIntent");
        PendingIntent decline = fromExtras(n.extras, "android.declineIntent");

        if (n.actions != null) {
            for (Notification.Action a : n.actions) {
                if (a.title == null || a.actionIntent == null) continue;
                String t = a.title.toString().toLowerCase(new Locale("tr"));
                String en = a.title.toString().toLowerCase(Locale.ROOT);
                if (t.contains("mesaj") || en.contains("message")) continue;
                if (answer == null && (t.contains("cevapla") || t.contains("yanıtla")
                        || t.contains("kabul") || en.contains("answer")
                        || en.contains("accept"))) {
                    answer = a.actionIntent;
                } else if (decline == null && (t.contains("reddet")
                        || en.contains("decline") || en.contains("reject"))) {
                    decline = a.actionIntent;
                }
            }
        }

        // Cevapla düğmesi yoksa arama çalmıyor (cevaplanmış veya giden arama)
        if (answer == null) {
            if (sbn.getKey().equals(callKey)) endCall();
            return;
        }

        CharSequence title = n.extras.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = n.extras.getCharSequence(Notification.EXTRA_TEXT);

        callKey = sbn.getKey();
        caller = title == null ? "Bilinmeyen" : title.toString();
        info = text == null ? "" : text.toString();
        appName = app;
        photo = n.getLargeIcon();
        answerIntent = answer;
        declineIntent = decline;

        showSicnorpNotification();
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
            case "com.whatsapp": return "WhatsApp";
            case "org.telegram.messenger": return "Telegram";
            case "com.instagram.android": return "Instagram";
            default: return null;
        }
    }

    private PendingIntent openScreen(int code, String command) {
        Intent i = new Intent(this, InCallUiActivity.class);
        i.putExtra("command", command);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(this, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void showSicnorpNotification() {
        PendingIntent open = openScreen(0, "show");

        RemoteViews buttons = new RemoteViews(getPackageName(), R.layout.notif_call);
        buttons.setTextViewText(R.id.nName, caller);
        buttons.setTextViewText(R.id.nInfo, info.isEmpty() ? appName : info);
        if (photo != null) buttons.setImageViewIcon(R.id.nPhoto, photo);
        buttons.setOnClickPendingIntent(R.id.nReddet, openScreen(1, "decline"));
        buttons.setOnClickPendingIntent(R.id.nSicnorp, openScreen(2, "sicnorp"));
        buttons.setOnClickPendingIntent(R.id.nCevapla, openScreen(3, "answer"));

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_phone_up)
                .setContentTitle(caller)
                .setContentText("Sicnorp araması — dokun")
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

        getSystemService(NotificationManager.class).notify(NOTIF_ID, notification);
    }
}