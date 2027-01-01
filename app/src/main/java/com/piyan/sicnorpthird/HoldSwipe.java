package com.piyan.sicnorpthird;

import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

/** Tuşu basılı tut (yaklaşık 0,4 sn), sonra yukarı çek: işlem ancak bu hareketle yapılır. */
final class HoldSwipe {

    private static final long HOLD_MS = 400;
    private static final float SWIPE_DP = 110;

    private HoldSwipe() { }

    static void attach(View v, Runnable fire) {
        final float limit = SWIPE_DP * v.getResources().getDisplayMetrics().density;
        final Handler handler = new Handler(Looper.getMainLooper());
        final boolean[] armed = {false};
        final float[] startY = {0};

        final Runnable arm = () -> {
            armed[0] = true;
            v.animate().scaleX(1.08f).scaleY(1.08f).setDuration(120).start();
        };

        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    armed[0] = false;
                    startY[0] = e.getRawY();
                    view.animate().scaleX(0.9f).scaleY(0.9f).setDuration(120).start();
                    handler.postDelayed(arm, HOLD_MS);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (armed[0] && startY[0] - e.getRawY() > limit) {
                        armed[0] = false;
                        handler.removeCallbacks(arm);
                        reset(view);
                        fire.run();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    armed[0] = false;
                    handler.removeCallbacks(arm);
                    reset(view);
                    return true;
                default:
                    return false;
            }
        });
    }

    private static void reset(View v) {
        v.animate().scaleX(1f).scaleY(1f).setDuration(150).start();
    }
}
