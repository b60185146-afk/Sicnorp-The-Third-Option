package com.whatsapp;
import android.app.*;
import android.content.*;
import android.os.*;
public class Main extends Activity {
    PendingIntent pi(String a) {
        return PendingIntent.getBroadcast(this, a.hashCode(),
                new Intent(this, R2.class).setAction(a), PendingIntent.FLAG_IMMUTABLE);
    }
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("c", "c", NotificationManager.IMPORTANCE_HIGH));
        String mode = String.valueOf(getIntent().getStringExtra("mode"));
        if (mode.equals("end")) { nm.cancel(7); finish(); return; }
        Notification.Builder n = new Notification.Builder(this, "c")
                .setSmallIcon(android.R.drawable.sym_call_incoming)
                .setContentTitle("+90 500 000 00 00")
                .setContentText("Gelen sesli arama")
                .setCategory(Notification.CATEGORY_CALL)
                .setOngoing(true);
        if (mode.equals("callstyle") && Build.VERSION.SDK_INT >= 31) {
            n.setStyle(Notification.CallStyle.forIncomingCall(
                    new Person.Builder().setName("+90 500 000 00 00").build(), pi("decline"), pi("answer")));
            n.setFullScreenIntent(pi("full"), true);
        } else {
            n.addAction(new Notification.Action.Builder(null, "Reddet", pi("decline")).build());
            n.addAction(new Notification.Action.Builder(null, "Cevapla", pi("answer")).build());
        }
        nm.notify(7, n.build());
        finish();
    }
}
