package com.piyan.sicnorpthird;

import android.app.PendingIntent;
import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

/** Konuşma sürerken ekranın üstünde duran, sayaçlı yüzen pencere. */
final class OngoingOverlay {

    private static View view;
    private static WindowManager wm;
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (view == null) return;
            updateTime(view);
            handler.postDelayed(this, 1000);
        }
    };

    static void show(Context ctx) {
        if (view != null) return;
        Context app = ctx.getApplicationContext();
        if (!Settings.canDrawOverlays(app)) {
            SicnorpNotificationListener.record(app,
                    "Konuşma ekranı açılamadı: \"Diğer uygulamaların üzerinde göster\" izni yok");
            return;
        }

        View v = LayoutInflater.from(app).inflate(R.layout.overlay_ongoing, null);
        ((TextView) v.findViewById(R.id.tvOngoingName)).setText(CallSession.caller);
        String number = CallSession.number(app);
        TextView num = v.findViewById(R.id.tvOngoingNumber);
        num.setText(number);
        num.setVisibility(number.isEmpty() ? View.GONE : View.VISIBLE);
        if (SicnorpNotificationListener.photo != null) {
            ((ImageView) v.findViewById(R.id.ivOngoingPhoto))
                    .setImageBitmap(SicnorpNotificationListener.photo);
        }
        ((TextView) v.findViewById(R.id.tvKapat)).setText(Dil.t(app, "Kapat", "Hang up"));
        ((TextView) v.findViewById(R.id.tvOngoingSicnorp)).setText("Sicnorp");
        ((TextView) v.findViewById(R.id.tvShrink)).setText(Dil.t(app, "Küçült", "Shrink"));
        ((TextView) v.findViewById(R.id.tvMute)).setText(Dil.t(app, "Sesini kapat", "Mute"));
        ((TextView) v.findViewById(R.id.tvMic)).setText(Dil.t(app, "Mikrofon", "Mic"));

        HoldSwipe.attach(v.findViewById(R.id.circleKapat), () -> finish(app, false));
        HoldSwipe.attach(v.findViewById(R.id.circleSicnorp), () -> finish(app, true));

        View.OnClickListener uncontrollable = x -> Toast.makeText(app, Dil.t(app,
                "Bu düğme WhatsApp'ı kontrol edemiyor, WhatsApp'tan yapın",
                "This button cannot control WhatsApp, use WhatsApp"), Toast.LENGTH_SHORT).show();
        v.findViewById(R.id.btnShrink).setOnClickListener(uncontrollable);
        v.findViewById(R.id.btnMute).setOnClickListener(uncontrollable);
        v.findViewById(R.id.btnMic).setOnClickListener(uncontrollable);

        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        try {
            wm = app.getSystemService(WindowManager.class);
            wm.addView(v, p);
        } catch (RuntimeException e) {
            SicnorpNotificationListener.record(app, "Konuşma ekranı gösterilemedi: " + e);
            return;
        }
        view = v;
        handler.post(tick);
    }

    static void hide() {
        handler.removeCallbacks(tick);
        if (view != null && wm != null) {
            try {
                wm.removeView(view);
            } catch (RuntimeException ignored) {
            }
        }
        view = null;
    }

    // Süre kabul anından beri duvar saatiyle hesaplanır; ekran kapansa da doğru kalır
    private static void updateTime(View v) {
        long sec = Math.max(0, (System.currentTimeMillis() - CallSession.startMs) / 1000);
        String time = String.format(Locale.ROOT, "%02d.%02d", sec / 60, sec % 60);
        ((TextView) v.findViewById(R.id.tvOngoingStatus)).setText(
                Dil.t(v.getContext(), "konuşma devam ediyor · " + time + " dk",
                        "call in progress · " + time + " min"));
    }

    private static void finish(Context app, boolean reCall) {
        PendingIntent hang = CallSession.hangUp;
        if (hang == null) {
            Toast.makeText(app, Dil.t(app, "Bu aramayı WhatsApp'tan bitirin",
                    "End this call in WhatsApp"), Toast.LENGTH_LONG).show();
            return;
        }
        String who = CallSession.caller;
        String appName = CallSession.app;
        try {
            hang.send();
        } catch (PendingIntent.CanceledException e) {
            Toast.makeText(app, Dil.t(app, "Arama artık aktif değil",
                    "The call is no longer active"), Toast.LENGTH_SHORT).show();
        }
        if (reCall) Callback.schedule(app, appName, who);
        CallSession.end(app);
    }
}
