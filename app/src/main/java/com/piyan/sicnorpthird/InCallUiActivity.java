package com.piyan.sicnorpthird;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.LinearLayout;
import java.util.Locale;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.ref.WeakReference;

public class InCallUiActivity extends Activity {

    private static WeakReference<InCallUiActivity> open = new WeakReference<>(null);

    static void close() {
        InCallUiActivity a = open.get();
        if (a != null && a.postponedUntil == 0) a.finish();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        open = new WeakReference<>(this);
        setContentView(R.layout.activity_incall_ui);
        // Açılış: ekran belirir, tuşlar alttan sırayla yükselir
        Motion.fadeIn(findViewById(android.R.id.content), 300);
        Motion.rise(findViewById(R.id.colReddet), 120);
        Motion.rise(findViewById(R.id.colKabul), 200);
        Motion.rise(findViewById(R.id.colSicnorp), 260);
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

        if (savedInstanceState != null && savedInstanceState.getLong("until") > 0) {
            // Ekran yeniden oluşturulduysa geri sayım kaldığı yerden sürer
            ((TextView) findViewById(R.id.tvCaller)).setText(savedInstanceState.getString("caller"));
            ((TextView) findViewById(R.id.tvApp)).setText(savedInstanceState.getString("app"));
            postponedKey = savedInstanceState.getString("key");
            showPostponed(savedInstanceState.getLong("until"));
            return;
        }
        handle(getIntent());
    }

    // 0: normal arama ekranı; aksi halde geri aramanın zamanı
    private long postponedUntil;
    private String postponedKey;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable countdown = new Runnable() {
        @Override
        public void run() {
            long left = (postponedUntil - System.currentTimeMillis() + 999) / 1000;
            if (left <= 0) {
                finish();
                return;
            }
            String time = String.format(Locale.ROOT, "%02d.%02d", left / 60, left % 60);
            ((TextView) findViewById(R.id.tvErteleme)).setText(Dil.t(InCallUiActivity.this,
                    "Arama Sicnorplandı,\narama " + time + " dakika ertelendi",
                    "Call Sicnorped,\ncall delayed " + time + " minutes"));
            handler.postDelayed(this, 200);
        }
    };

    private void showPostponed(long until) {
        postponedUntil = until;
        setPostponedViews(true);
        handler.removeCallbacks(countdown);
        countdown.run();
    }

    // Geri sayımda düğmeler ve arama bilgisi gizlenir, isim avatarın altına gelir
    private void setPostponedViews(boolean postponed) {
        int call = postponed ? View.GONE : View.VISIBLE;
        findViewById(R.id.tvNumber).setVisibility(call);
        findViewById(R.id.colReddet).setVisibility(call);
        findViewById(R.id.colKabul).setVisibility(call);
        findViewById(R.id.colSicnorp).setVisibility(call);
        View erteleme = findViewById(R.id.tvErteleme);
        boolean wasHidden = erteleme.getVisibility() != View.VISIBLE;
        erteleme.setVisibility(postponed ? View.VISIBLE : View.GONE);
        if (postponed && wasHidden) Motion.fadeIn(erteleme, 350);
        View caller = findViewById(R.id.tvCaller);
        LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) caller.getLayoutParams();
        params.topMargin = Math.round((postponed ? -6 : 8)
                * getResources().getDisplayMetrics().density);
        caller.setLayoutParams(params);
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (postponedUntil == 0) return;
        state.putLong("until", postponedUntil);
        state.putString("key", postponedKey);
        state.putString("caller",
                ((TextView) findViewById(R.id.tvCaller)).getText().toString());
        state.putString("app", ((TextView) findViewById(R.id.tvApp)).getText().toString());
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(countdown);
        super.onDestroy();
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
        String key = SicnorpNotificationListener.callKey;
        if (postponedUntil > 0) {
            // Ertelenen aramanın son güncellemeleri ekranı değiştirmesin
            if (key == null || key.equals(postponedKey)) return;
            // Yeni bir arama geldi: normal ekrana dön
            postponedUntil = 0;
            handler.removeCallbacks(countdown);
            setPostponedViews(false);
        } else if (key == null) {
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
        // Aynı komut ikinci kez çalışmasın
        intent.removeExtra("command");
        if (command != null && !command.equals("show")) run(command);
    }

    private void run(String command) {
        if ("test".equals(SicnorpNotificationListener.callKey)) {
            Toast.makeText(this, Dil.t(this, "Test: düğme çalışıyor", "Test: button works")
                    + " (" + command + ")",
                    Toast.LENGTH_LONG).show();
            getSystemService(NotificationManager.class)
                    .cancel(SicnorpNotificationListener.NOTIF_ID);
            if (command.equals("sicnorp")) {
                int minutes = getSharedPreferences("sicnorp_prefs", MODE_PRIVATE)
                        .getInt("delay_minutes", 5);
                postponedKey = "test";
                showPostponed(System.currentTimeMillis() + minutes * 60_000L);
            } else {
                finish();
            }
            return;
        }
        CallHistory.add(this, SicnorpNotificationListener.caller,
                SicnorpNotificationListener.appName, command);
        long until = -1;
        postponedKey = SicnorpNotificationListener.callKey;
        if (command.equals("answer")) {
            send(SicnorpNotificationListener.answerIntent);
        } else {
            if (command.equals("sicnorp")) {
                until = Callback.schedule(this, SicnorpNotificationListener.appName,
                        SicnorpNotificationListener.caller);
                // Ret bildirimi kaldırmadan önce ekran "kapanmasın" durumuna geçer
                if (until > 0) showPostponed(until);
            }
            send(SicnorpNotificationListener.declineIntent);
        }
        getSystemService(NotificationManager.class)
                .cancel(SicnorpNotificationListener.NOTIF_ID);
        // Geri arama kurulamadıysa sayacak bir süre yok, ekran kapanır
        if (until <= 0) finish();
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