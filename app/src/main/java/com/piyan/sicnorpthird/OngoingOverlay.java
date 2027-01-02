package com.piyan.sicnorpthird;

import android.animation.ValueAnimator;
import android.app.PendingIntent;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;

/** Konuşma sırasında ekranın üstünde duran ekran. Küçülünce sadece bir balon kalır. */
final class OngoingOverlay {

    // Tasarım tuvali (px). Her öğe ekran boyutuna oranla yerleşir.
    private static final float DW = 1080f;
    private static final float DH = 2300f;

    private static Context appCtx;
    private static WindowManager wm;
    private static WindowManager.LayoutParams fullParams;
    private static FrameLayout full;
    private static ImageView bubble;
    private static TextView status;
    private static TextView labelSpeaker;
    private static TextView labelMic;
    private static WaveView waves;
    private static float sx;
    private static float sy;
    private static boolean collapsed;
    private static boolean micMuted;
    private static boolean speakerMuted;

    private static final Handler handler = new Handler(Looper.getMainLooper());
    private static final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (full == null) return;
            updateTime();
            handler.postDelayed(this, 1000);
        }
    };

    static void show(Context ctx) {
        if (full != null) return;
        Context app = ctx.getApplicationContext();
        appCtx = app;
        if (!Settings.canDrawOverlays(app)) {
            SicnorpNotificationListener.record(app,
                    "Konuşma ekranı açılamadı: \"Diğer uygulamaların üzerinde göster\" izni yok");
            return;
        }
        wm = app.getSystemService(WindowManager.class);
        sx = app.getResources().getDisplayMetrics().widthPixels / DW;
        sy = app.getResources().getDisplayMetrics().heightPixels / DH;
        full = buildFull(app);
        fullParams = params(app, true);
        try {
            wm.addView(full, fullParams);
        } catch (RuntimeException e) {
            SicnorpNotificationListener.record(app, "Konuşma ekranı gösterilemedi: " + e);
            full = null;
            return;
        }
        collapsed = false;
        Motion.windowIn(full);
        waves.start();
        handler.post(tick);
    }

    static void hide() {
        handler.removeCallbacks(tick);
        if (waves != null) waves.stop();
        if (appCtx != null) {
            // Sessize alınan mikrofon ve ses, arama bitince geri açılır
            try {
                AudioManager am = appCtx.getSystemService(AudioManager.class);
                if (micMuted) am.setMicrophoneMute(false);
                if (speakerMuted) {
                    am.adjustStreamVolume(AudioManager.STREAM_VOICE_CALL, AudioManager.ADJUST_UNMUTE, 0);
                }
            } catch (RuntimeException ignored) {
            }
        }
        if (wm != null) {
            try {
                if (full != null && !collapsed) wm.removeView(full);
            } catch (RuntimeException ignored) {
            }
            try {
                if (bubble != null && collapsed) wm.removeView(bubble);
            } catch (RuntimeException ignored) {
            }
        }
        full = null;
        bubble = null;
        waves = null;
        status = null;
        labelSpeaker = null;
        labelMic = null;
        collapsed = false;
        micMuted = false;
        speakerMuted = false;
    }

    private static FrameLayout buildFull(Context app) {
        FrameLayout root = new FrameLayout(app);
        root.setBackgroundResource(R.drawable.call_backdrop);

        // Avatarın etrafında yavaşça genişleyen şeffaf dalgalar
        waves = new WaveView(app, 558 * sx, 935 * sy, 345 * sx);
        root.addView(waves, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        View outer = new View(app);
        outer.setBackgroundResource(R.drawable.ongoing_halo_outer);
        circle(root, outer, 90, 470, 930);
        View inner = new View(app);
        inner.setBackgroundResource(R.drawable.ongoing_halo_inner);
        circle(root, inner, 150, 530, 810);
        circle(root, avatar(app), 213, 590, 690);

        TextView name = text(app, 105 * sx, "#FFFFFF");
        name.setText(CallSession.caller == null ? "" : CallSession.caller);
        box(root, name, 0, 1280, 1080, 110);

        TextView number = text(app, 64 * sx, "#D8D6E8");
        number.setText(CallSession.number(app));
        box(root, number, 0, 1390, 1080, 70);

        status = text(app, 52 * sx, "#D8D6E8");
        box(root, status, 0, 1462, 1080, 60);
        updateTime();

        // Büyük tuşlar: basılı tut, sonra yukarı çek
        FrameLayout kapat = round(app, R.drawable.circle_red, R.drawable.ic_phone_down, false);
        circle(root, kapat, 302, 1745, 220);
        HoldSwipe.attach(kapat, () -> finish(false));
        FrameLayout sicnorp = round(app, R.drawable.circle_purple, R.drawable.ic_phone_up, true);
        circle(root, sicnorp, 566, 1745, 220);
        HoldSwipe.attach(sicnorp, () -> finish(true));

        TextView lKapat = text(app, 62 * sx, "#FF5A5A");
        lKapat.setText(Dil.t(app, "Kapat", "Hang up"));
        box(root, lKapat, 302, 1950, 220, 80);
        TextView lSicnorp = text(app, 62 * sx, "#7C74FF");
        lSicnorp.setText("Sicnorp");
        box(root, lSicnorp, 566, 1965, 220, 80);

        // Alt sıra: küçült, sesini kapat, mikrofon
        FrameLayout shrink = smallCircle(app, R.drawable.ic_ongoing_shrink);
        circle(root, shrink, 227, 2035, 190);
        shrink.setOnClickListener(v -> collapse());
        Motion.pressable(shrink);
        TextView lShrink = smallLabel(app, Dil.t(app, "Küçült", "Shrink"));
        box(root, lShrink, 202, 2215, 240, 80);

        FrameLayout speaker = smallCircle(app, R.drawable.ic_ongoing_mute);
        circle(root, speaker, 450, 2035, 190);
        speaker.setOnClickListener(v -> toggleSpeaker());
        Motion.pressable(speaker);
        labelSpeaker = smallLabel(app, Dil.t(app, "Sesini kapat", "Mute"));
        box(root, labelSpeaker, 425, 2215, 240, 80);

        FrameLayout mic = smallCircle(app, R.drawable.ic_ongoing_mic);
        circle(root, mic, 671, 2035, 190);
        mic.setOnClickListener(v -> toggleMic());
        Motion.pressable(mic);
        labelMic = smallLabel(app, Dil.t(app, "Mikrofon", "Mic"));
        box(root, labelMic, 646, 2215, 240, 80);

        // Sol üst: ekranı küçült, arama sürer
        FrameLayout close = smallCircle(app, R.drawable.ic_ongoing_close);
        circle(root, close, 50, 90, 110);
        close.setOnClickListener(v -> collapse());
        Motion.pressable(close);
        return root;
    }

    private static void collapse() {
        if (full == null || collapsed) return;
        ImageView b = new ImageView(appCtx);
        b.setScaleType(ImageView.ScaleType.CENTER_CROP);
        b.setBackgroundResource(R.drawable.ongoing_circle_dim);
        if (SicnorpNotificationListener.photo != null) {
            b.setImageBitmap(SicnorpNotificationListener.photo);
        } else {
            b.setImageResource(R.drawable.ic_avatar_line);
        }
        b.setOnClickListener(v -> expand());
        try {
            wm.addView(b, params(appCtx, false));
            wm.removeView(full);
            bubble = b;
            collapsed = true;
            // Baloncuk yaylanarak açılır
            b.setAlpha(0f);
            b.setScaleX(0.5f);
            b.setScaleY(0.5f);
            b.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(340)
                    .setInterpolator(Motion.SPRING).start();
        } catch (RuntimeException ignored) {
        }
    }

    private static void expand() {
        if (!collapsed || bubble == null) return;
        try {
            wm.addView(full, fullParams);
            wm.removeView(bubble);
            Motion.windowIn(full);
        } catch (RuntimeException ignored) {
        }
        bubble = null;
        collapsed = false;
    }

    private static void toggleMic() {
        micMuted = !micMuted;
        try {
            appCtx.getSystemService(AudioManager.class).setMicrophoneMute(micMuted);
        } catch (RuntimeException e) {
            micMuted = false;
            Toast.makeText(appCtx, Dil.t(appCtx, "Mikrofon kontrol edilemedi",
                    "Could not control the microphone"), Toast.LENGTH_SHORT).show();
        }
        labelMic.setText(micMuted
                ? Dil.t(appCtx, "Mikrofon aç", "Mic on")
                : Dil.t(appCtx, "Mikrofon", "Mic"));
    }

    private static void toggleSpeaker() {
        speakerMuted = !speakerMuted;
        try {
            appCtx.getSystemService(AudioManager.class).adjustStreamVolume(
                    AudioManager.STREAM_VOICE_CALL,
                    speakerMuted ? AudioManager.ADJUST_MUTE : AudioManager.ADJUST_UNMUTE, 0);
        } catch (RuntimeException e) {
            speakerMuted = false;
        }
        labelSpeaker.setText(speakerMuted
                ? Dil.t(appCtx, "Sesi aç", "Unmute")
                : Dil.t(appCtx, "Sesini kapat", "Mute"));
    }

    private static void finish(boolean reCall) {
        Context app = appCtx;
        if (CallSession.test) {
            Toast.makeText(app, Dil.t(app, "Test araması kapatıldı",
                    "Test call ended"), Toast.LENGTH_SHORT).show();
            CallSession.end(app);
            return;
        }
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

    private static void updateTime() {
        if (status == null || appCtx == null) return;
        long sec = Math.max(0, (System.currentTimeMillis() - CallSession.startMs) / 1000);
        String time = String.format(Locale.ROOT, "%02d.%02d", sec / 60, sec % 60);
        status.setText(Dil.t(appCtx, "konuşma devam ediyor · " + time + " dk",
                "call in progress · " + time + " min"));
    }

    private static WindowManager.LayoutParams params(Context app, boolean expanded) {
        int type = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        if (expanded) {
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                    type, flags, PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.TOP | Gravity.START;
            return p;
        }
        float density = app.getResources().getDisplayMetrics().density;
        int size = Math.round(112 * density);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                size, size, type, flags, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.END;
        p.x = Math.round(16 * density);
        p.y = Math.round(120 * density);
        return p;
    }

    // Yerleşim yardımcıları: x, y, boyutlar tasarım pikseli
    private static void box(FrameLayout root, View v, float x, float y, float w, float h) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                Math.round(w * sx), Math.round(h * sy));
        lp.leftMargin = Math.round(x * sx);
        lp.topMargin = Math.round(y * sy);
        root.addView(v, lp);
    }

    private static void circle(FrameLayout root, View v, float x, float y, float d) {
        int s = Math.round(d * sx);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(s, s);
        lp.leftMargin = Math.round(x * sx);
        lp.topMargin = Math.round(y * sy);
        root.addView(v, lp);
    }

    private static ImageView avatar(Context app) {
        ImageView iv = new ImageView(app);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (SicnorpNotificationListener.photo != null) {
            iv.setImageBitmap(SicnorpNotificationListener.photo);
        } else {
            iv.setImageResource(R.drawable.ic_avatar_line);
        }
        return iv;
    }

    private static TextView text(Context c, float px, String color) {
        TextView t = new TextView(c);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px);
        t.setTextColor(Color.parseColor(color));
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    private static TextView smallLabel(Context app, String label) {
        TextView t = text(app, 52 * sx, "#FFFFFF");
        t.setText(label);
        return t;
    }

    private static FrameLayout round(Context app, int bg, int icon, boolean mirror) {
        FrameLayout f = new FrameLayout(app);
        f.setBackgroundResource(bg);
        ImageView iv = new ImageView(app);
        iv.setImageResource(icon);
        iv.setImageTintList(ColorStateList.valueOf(Color.WHITE));
        int pad = Math.round(55 * sx);
        iv.setPadding(pad, pad, pad, pad);
        if (mirror) iv.setScaleX(-1f);
        f.addView(iv, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        return f;
    }

    private static FrameLayout smallCircle(Context app, int icon) {
        FrameLayout f = new FrameLayout(app);
        f.setBackgroundResource(R.drawable.ongoing_circle_dim);
        ImageView iv = new ImageView(app);
        iv.setImageResource(icon);
        int pad = Math.round(40 * sx);
        iv.setPadding(pad, pad, pad, pad);
        f.addView(iv, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        return f;
    }

    // Avatar çevresindeki dalgalar
    private static final class WaveView extends View {
        private final float cx;
        private final float cy;
        private final float r0;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);

        WaveView(Context c, float cx, float cy, float r0) {
            super(c);
            this.cx = cx;
            this.cy = cy;
            this.r0 = r0;
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(Color.WHITE);
            paint.setStrokeWidth(2.5f * c.getResources().getDisplayMetrics().density);
            anim.setDuration(3600);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.setInterpolator(new LinearInterpolator());
            anim.addUpdateListener(a -> invalidate());
        }

        void start() {
            if (!anim.isRunning()) anim.start();
        }

        void stop() {
            anim.cancel();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float t = anim.getAnimatedFraction();
            for (int i = 0; i < 3; i++) {
                float p = (t + i / 3f) % 1f;
                paint.setAlpha(Math.round(110 * (1f - p)));
                canvas.drawCircle(cx, cy, r0 * (1f + 0.45f * p), paint);
            }
        }
    }
}
