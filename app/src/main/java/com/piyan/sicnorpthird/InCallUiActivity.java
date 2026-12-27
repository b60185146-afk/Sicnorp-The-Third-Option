package com.piyan.sicnorpthird;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

public class InCallUiActivity extends Activity {

    private static final int NOTIF_ID = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_incall_ui);

        String caller = getIntent().getStringExtra("caller");
        String number = getIntent().getStringExtra("number");

        TextView tvCaller = findViewById(R.id.tvCaller);
        TextView tvNumber = findViewById(R.id.tvNumber);

        if (caller != null) tvCaller.setText(caller);
        if (number != null) tvNumber.setText(number);

        ImageView glowRed = findViewById(R.id.glowRed);
        ImageView glowGreen = findViewById(R.id.glowGreen);
        ImageView glowPurple = findViewById(R.id.glowPurple);

        applyBlurGlow(glowRed, Color.parseColor("#F01414"));
        applyBlurGlow(glowGreen, Color.parseColor("#22D45A"));
        applyBlurGlow(glowPurple, Color.parseColor("#5B2BE0"));

        pulse(glowRed);
        pulse(glowGreen);
        pulse(glowPurple);

        Button btnReddet = findViewById(R.id.btnReddet);
        Button btnKabul = findViewById(R.id.btnKabul);
        Button btnSicnorp = findViewById(R.id.btnSicnorp);

        btnReddet.setOnClickListener(v -> {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.cancel(NOTIF_ID);
            finish();
        });

        btnKabul.setOnClickListener(v -> {
            Intent wa = getPackageManager().getLaunchIntentForPackage("com.whatsapp");
            if (wa != null) {
                wa.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(wa);
            }
            finish();
        });

        btnSicnorp.setOnClickListener(v -> {
            int delayMin = getSharedPreferences("sicnorp_prefs", MODE_PRIVATE)
                    .getInt("delay_minutes", 5);

            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.cancel(NOTIF_ID);

            Toast.makeText(this, delayMin + " dakika sonra tekrar sorulacak",
                    Toast.LENGTH_SHORT).show();

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                Intent again = new Intent(this, InCallUiActivity.class);
                again.putExtra("caller", caller);
                again.putExtra("number", number);
                again.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(again);
            }, delayMin * 60_000L);

            finish();
        });
    }

    private void applyBlurGlow(ImageView view, int color) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (view.getDrawable() != null) {
                view.getDrawable().setColorFilter(color,
                        android.graphics.PorterDuff.Mode.SRC_IN);
                view.setRenderEffect(
                        android.graphics.RenderEffect.createBlurEffect(
                                40f, 40f, android.graphics.Shader.TileMode.CLAMP));
            }
        }
    }

    private void pulse(View view) {
        ObjectAnimator anim = ObjectAnimator.ofFloat(view, "alpha", 0.45f, 1f);
        anim.setDuration(1600);
        anim.setRepeatMode(ValueAnimator.REVERSE);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.start();
    }
}