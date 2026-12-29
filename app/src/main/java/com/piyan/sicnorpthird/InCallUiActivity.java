package com.piyan.sicnorpthird;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.ref.WeakReference;

public class InCallUiActivity extends Activity {

    private static WeakReference<InCallUiActivity> open = new WeakReference<>(null);

    static void close() {
        InCallUiActivity a = open.get();
        if (a != null) a.finish();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        open = new WeakReference<>(this);
        setContentView(R.layout.activity_incall_ui);
        // Koyu ekran: sistem çubukları arka planla aynı tonda, simgeler açık renk
        getWindow().setStatusBarColor(Color.parseColor("#33303F"));
        getWindow().setNavigationBarColor(Color.parseColor("#141414"));
        getWindow().getDecorView().setSystemUiVisibility(0);

        ((TextView) findViewById(R.id.tvReddet)).setText(Dil.t(this, "Reddet", "Decline"));
        ((TextView) findViewById(R.id.tvKabul)).setText(Dil.t(this, "Kabul et", "Accept"));
        ((TextView) findViewById(R.id.tvSicnorp)).setText("Sicnorp");

        findViewById(R.id.btnReddet).setOnClickListener(v -> press(v, "decline"));
        findViewById(R.id.btnKabul).setOnClickListener(v -> press(v, "answer"));
        findViewById(R.id.btnSicnorp).setOnClickListener(v -> press(v, "sicnorp"));

        handle(getIntent());
    }

    private boolean pressed;

    // Tuş küçülüp geri büyür; dalga görünsün diye işlem animasyondan sonra yapılır
    private void press(View button, String command) {
        if (pressed) return;
        pressed = true;
        // Sicnorp simgesi aynalı (scaleX = -1), yönü korunur
        float direction = Math.signum(button.getScaleX());
        button.animate().scaleX(0.86f * direction).scaleY(0.86f).setDuration(120)
                .withEndAction(() -> button.animate().scaleX(direction).scaleY(1f)
                        .setDuration(180)
                        .withEndAction(() -> {
                            pressed = false;
                            // Bu arada arama bittiyse hiçbir şey yapma
                            if (!isFinishing() && SicnorpNotificationListener.callKey != null) {
                                run(command);
                            }
                        }));
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handle(intent);
    }

    private void handle(Intent intent) {
        if (SicnorpNotificationListener.callKey == null) {
            finish();
            return;
        }
        ((TextView) findViewById(R.id.tvCaller)).setText(SicnorpNotificationListener.caller);
        ((TextView) findViewById(R.id.tvNumber)).setText(SicnorpNotificationListener.info);
        ((TextView) findViewById(R.id.tvApp))
                .setText("By: " + SicnorpNotificationListener.appName);

        ImageView avatar = findViewById(R.id.ivPhoto);
        if (SicnorpNotificationListener.photo != null) {
            int ring = Math.round(4 * getResources().getDisplayMetrics().density);
            avatar.setPadding(ring, ring, ring, ring);
            avatar.setBackgroundResource(R.drawable.avatar_ring);
            avatar.setImageBitmap(SicnorpNotificationListener.photo);
        } else {
            avatar.setPadding(0, 0, 0, 0);
            avatar.setBackground(null);
            avatar.setImageResource(R.drawable.ic_avatar_line);
        }

        String command = intent.getStringExtra("command");
        if (command != null && !command.equals("show")) run(command);
    }

    private void run(String command) {
        if ("test".equals(SicnorpNotificationListener.callKey)) {
            Toast.makeText(this, Dil.t(this, "Test: düğme çalışıyor", "Test: button works")
                    + " (" + command + ")",
                    Toast.LENGTH_LONG).show();
            getSystemService(NotificationManager.class)
                    .cancel(SicnorpNotificationListener.NOTIF_ID);
            finish();
            return;
        }
        CallHistory.add(this, SicnorpNotificationListener.caller,
                SicnorpNotificationListener.appName, command);
        if (command.equals("answer")) {
            send(SicnorpNotificationListener.answerIntent);
        } else {
            send(SicnorpNotificationListener.declineIntent);
            if (command.equals("sicnorp")) {
                Callback.schedule(this, SicnorpNotificationListener.appName,
                        SicnorpNotificationListener.caller);
            }
        }
        getSystemService(NotificationManager.class)
                .cancel(SicnorpNotificationListener.NOTIF_ID);
        finish();
    }

    // Asıl uygulamanın Cevapla / Reddet düğmesine basar
    private void send(PendingIntent pi) {
        if (pi == null) {
            Toast.makeText(this, Dil.t(this, "Bu işlem yapılamadı, aramayı uygulamadan yönet: ",
                    "That did not work, use the call app: ")
                    + SicnorpNotificationListener.appName,
                    Toast.LENGTH_LONG).show();
            return;
        }
        try {
            Bundle options = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                options = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                        .toBundle();
            }
            pi.send(this, 0, null, null, null, null, options);
        } catch (PendingIntent.CanceledException e) {
            Toast.makeText(this, Dil.t(this, "Arama artık aktif değil", "The call is no longer active"), Toast.LENGTH_SHORT).show();
        }
    }
}