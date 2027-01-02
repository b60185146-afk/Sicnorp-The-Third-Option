package com.piyan.sicnorpthird;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Interpolator;
import android.view.animation.OvershootInterpolator;
import android.view.animation.PathInterpolator;

/** Ortak yumuşak animasyonlar: iOS/Material benzeri eğriler, basma efekti, giriş ve geçişler. */
final class Motion {

    // Hızlı başlayıp yumuşakça duran eğri (Material "emphasized decelerate")
    static final Interpolator EASE = new PathInterpolator(0.2f, 0f, 0f, 1f);
    // Hafif geri yaylanma (iOS'a yakın yay hissi)
    static final Interpolator SPRING = new OvershootInterpolator(1.15f);

    private Motion() {
    }

    private static float dp(View v, float d) {
        return d * v.getResources().getDisplayMetrics().density;
    }

    /** Basınca hafifçe küçülür, bırakınca yaylanarak geri döner. Tıklama olayı korunur. */
    static void pressable(View v) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().cancel();
                    view.animate().scaleX(0.95f).scaleY(0.95f).setDuration(110)
                            .setInterpolator(EASE).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().cancel();
                    view.animate().scaleX(1f).scaleY(1f).setDuration(300)
                            .setInterpolator(SPRING).start();
                    break;
                default:
                    break;
            }
            return false;
        });
    }

    /** Aşağıdan hafifçe yükselerek ve belirerek gelir. */
    // Giriş animasyonu ObjectAnimator ile yapılır; dokunma efektleri (ViewPropertyAnimator)
    // bunu iptal etmez, böylece öğe yarı saydam kalmaz
    static void rise(View v, long delay) {
        v.setAlpha(0f);
        v.setTranslationY(dp(v, 14));
        AnimatorSet set = new AnimatorSet();
        set.playTogether(
                ObjectAnimator.ofFloat(v, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(v, View.TRANSLATION_Y, dp(v, 14), 0f));
        set.setStartDelay(delay);
        set.setDuration(420);
        set.setInterpolator(EASE);
        set.start();
    }

    /** Çocukları sırayla (kademeli) yükselterek gösterir. */
    static void stagger(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() == View.VISIBLE) {
                rise(child, Math.min(i, 10) * 45L);
            }
        }
    }

    /** Yumuşakça belirir. */
    static void fadeIn(View v, long duration) {
        v.setAlpha(0f);
        ObjectAnimator a = ObjectAnimator.ofFloat(v, View.ALPHA, 0f, 1f);
        a.setDuration(duration);
        a.setInterpolator(EASE);
        a.start();
    }

    /** Seçildiğinde kısa bir "nefes" efekti. */
    static void pop(View v) {
        v.animate().cancel();
        v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(100).setInterpolator(EASE)
                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f)
                        .setDuration(280).setInterpolator(SPRING).start())
                .start();
    }

    /** Yazı değiştiğinde hafif bir solma efekti. */
    static void changed(View v) {
        v.animate().cancel();
        v.animate().alpha(0.35f).setDuration(120).setInterpolator(EASE)
                .withEndAction(() -> v.animate().alpha(1f).setDuration(240)
                        .setInterpolator(EASE).start())
                .start();
    }

    /** Pencere (tam ekran) açılırken hafif büyüyerek belirir. */
    static void windowIn(View v) {
        v.animate().cancel();
        v.setAlpha(0f);
        v.setScaleX(0.96f);
        v.setScaleY(0.96f);
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(380)
                .setInterpolator(EASE).start();
    }
}
