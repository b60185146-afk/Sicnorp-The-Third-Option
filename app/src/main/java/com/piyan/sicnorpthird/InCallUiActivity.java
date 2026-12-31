package com.piyan.sicnorpthird;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityOptions;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.Locale;

public class InCallUiActivity extends Activity {

    private static WeakReference<InCallUiActivity> open = new WeakReference<>(null);
    private CountDownTimer timer;

    static void close() {
        InCallUiActivity a = open.get();
        if (a != null) a.finish();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        open = new WeakReference<>(this);
        setContentView(R.layout.activity_incall_ui);
        getWindow().setNavigationBarColor(Color.parseColor("#05080E"));

        glow(R.id.glowRed, "#FF0000");
        glow(R.id.glowGreen, "#00E676");
        glow(R.id.glowPurple, "#4B00FF");

        findViewById(R.id.btnReddet).setOnClickListener(v -> run("decline"));
        findViewById(R.id.btnKabul).setOnClickListener(v -> run("answer"));
        findViewById(R.id.btnSicnorp).setOnClickListener(v -> run("sicnorp"));

        handle(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handle(intent);
    }

    @Override
    protected void onDestroy() {
        if (timer != null) timer.cancel();
        super.onDestroy();
    }

    private void handle(Intent intent) {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        findViewById(R.id.buttons).setVisibility(View.VISIBLE);
        findViewById(R.id.tvCountdown).setVisibility(View.GONE);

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
            avatar.setImageResource(R.drawable.ic_avatar);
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
        if (command.equals("answer")) {
            send(SicnorpNotificationListener.answerIntent);
            getSystemService(NotificationManager.class)
                    .cancel(SicnorpNotificationListener.NOTIF_ID);
            finish();
            return;
        }
        if (command.equals("sicnorp")) {
            send(SicnorpNotificationListener.declineIntent);
            Callback.schedule(this, SicnorpNotificationListener.appName,
                    SicnorpNotificationListener.caller);
            getSystemService(NotificationManager.class)
                    .cancel(SicnorpNotificationListener.NOTIF_ID);
            startCountdown();
            return;
        }
        // decline
        send(SicnorpNotificationListener.declineIntent);
        getSystemService(NotificationManager.class)
                .cancel(SicnorpNotificationListener.NOTIF_ID);
        finish();
    }

    private void startCountdown() {
        findViewById(R.id.buttons).setVisibility(View.GONE);
        TextView tv = findViewById(R.id.tvCountdown);
        tv.setVisibility(View.VISIBLE);

        long minutes = getSharedPreferences("sicnorp_prefs", MODE_PRIVATE)
                .getInt("delay_minutes", 5);
        long millis = minutes * 60_000L;

        timer = new CountDownTimer(millis, 1000) {
            @Override
            public void onTick(long left) {
                long totalSec = (left + 999) / 1000;
                long m = totalSec / 60;
                long s = totalSec % 60;
                tv.setText(String.format(Locale.US, "%02d.%02d dakika", m, s));
            }

            @Override
            public void onFinish() {
                tv.setText("00.00 dakika");
                finish();
            }
        };
        timer.start();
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

    private void glow(int id, String hex) {
        View view = findViewById(id);
        int color = Color.parseColor(hex);
        int clear = color & 0x00FFFFFF;
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        g.setColors(new int[]{color, color, clear});
        g.setGradientRadius(64 * getResources().getDisplayMetrics().density);
        view.setBackground(g);

        ObjectAnimator anim = ObjectAnimator.ofFloat(view, "alpha", 0.45f, 1f);
        anim.setDuration(1600);
        anim.setRepeatMode(ValueAnimator.REVERSE);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.start();
    }
}