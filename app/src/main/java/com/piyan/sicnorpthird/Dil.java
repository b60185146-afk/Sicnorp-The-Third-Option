package com.piyan.sicnorpthird;

import android.content.Context;

final class Dil {
    static String t(Context c, String tr, String en) {
        boolean english = "en".equals(c.getSharedPreferences("sicnorp_prefs",
                Context.MODE_PRIVATE).getString("lang", "tr"));
        return english ? en : tr;
    }
}
