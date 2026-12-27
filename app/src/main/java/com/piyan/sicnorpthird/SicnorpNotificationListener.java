package com.piyan.sicnorpthird;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import androidx.core.app.NotificationCompat;

public class SicnorpNotificationListener extends NotificationListenerService {

    private static final int NOTIF_ID = 1001;
    private static final String CHANNEL_ID = "sicnorp_calls";

    private static final String[] TARGET_PACKAGES = {
            "com.whatsapp",
            "org.telegram.messenger",
            "com.instagram.android"
    };

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID,
                    "Sicnorp aramaları",
                    NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Sicnorp arama bildirimleri");
            ch.enableVibration(true);
            ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);

            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(ch);
        }
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (!isTargetPackage(sbn.getPackageName())) return;

        Notification n = sbn.getNotification();
        if (n == null) return;

        if (!Notification.CATEGORY_CALL.equals(n.category)) return;

        Bundle extras = n.extras;
        String caller = extras.getString(Notification.EXTRA_TITLE, "Bilinmeyen");
        String number = extras.getString(Notification.EXTRA_TEXT, "");

        showSicnorpNotification(caller, number);
    }

    private boolean isTargetPackage(String pkg) {
        for (String target : TARGET_PACKAGES) {
            if (target.equals(pkg)) return true;
        }
        return false;
    }

    private void showSicnorpNotification(String caller, String number) {
        Intent full = new Intent(this, InCallUiActivity.class);
        full.putExtra("caller", caller);
        full.putExtra("number", number);
        full.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pi = PendingIntent.getActivity(
                this, 0, full,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_avatar)
                .setContentTitle(caller)
                .setContentText("Sicnorp araması — dokun")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setFullScreenIntent(pi, true)
                .setContentIntent(pi)
                .setAutoCancel(true);

        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.notify(NOTIF_ID, b.build());
    }
}