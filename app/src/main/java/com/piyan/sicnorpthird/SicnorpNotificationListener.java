package com.piyan.sicnorpthird;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import androidx.core.app.NotificationCompat;

public class SicnorpNotificationListener extends NotificationListenerService {

    private static final String WA_PKG = "com.whatsapp";
    private static final int NOTIF_ID = 1001;

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (!WA_PKG.equals(sbn.getPackageName())) return;

        Notification n = sbn.getNotification();
        if (n == null) return;

        if (!Notification.CATEGORY_CALL.equals(n.category)) return;

        Bundle extras = n.extras;
        String caller = extras.getString(Notification.EXTRA_TITLE, "Bilinmeyen");
        String number = extras.getString(Notification.EXTRA_TEXT, "");

        showSicnorpNotification(caller, number);
    }

    private void showSicnorpNotification(String caller, String number) {
        Intent full = new Intent(this, InCallUiActivity.class);
        full.putExtra("caller", caller);
        full.putExtra("number", number);
        full.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pi = PendingIntent.getActivity(
                this, 0, full,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(this, "sicnorp_calls")
                .setSmallIcon(R.drawable.ic_avatar)
                .setContentTitle(caller)
                .setContentText("Sicnorp araması — dokun")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setContentIntent(pi)
                .setAutoCancel(true);

        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.notify(NOTIF_ID, b.build());
    }
}