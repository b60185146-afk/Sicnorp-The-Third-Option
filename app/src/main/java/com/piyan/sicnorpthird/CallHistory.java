package com.piyan.sicnorpthird;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Yalnızca Sicnorp'un kendi geçmişi: Sicnorp düğmeleriyle yönetilen ve geri aranan aramalar. */
final class CallHistory {

    static final String CALLBACK = "callback";
    private static final int MAX = 200;

    static final class Entry {
        String name;
        String app;
        String action; // answer, decline, sicnorp, callback
        long date;
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("sicnorp_history", Context.MODE_PRIVATE);
    }

    static void add(Context c, String name, String app, String action) {
        try {
            JSONArray old = new JSONArray(prefs(c).getString("list", "[]"));
            JSONArray list = new JSONArray();
            list.put(new JSONObject().put("name", name).put("app", app)
                    .put("action", action).put("date", System.currentTimeMillis()));
            for (int i = 0; i < old.length() && list.length() < MAX; i++) {
                list.put(old.get(i));
            }
            prefs(c).edit().putString("list", list.toString()).apply();
        } catch (JSONException e) {
            prefs(c).edit().remove("list").apply();
        }
    }

    // En yeni kayıt en başta
    static List<Entry> all(Context c) {
        List<Entry> result = new ArrayList<>();
        try {
            JSONArray list = new JSONArray(prefs(c).getString("list", "[]"));
            for (int i = 0; i < list.length(); i++) {
                JSONObject o = list.getJSONObject(i);
                Entry e = new Entry();
                e.name = o.optString("name");
                e.app = o.optString("app");
                e.action = o.optString("action");
                e.date = o.optLong("date");
                result.add(e);
            }
        } catch (JSONException ignored) {
        }
        return result;
    }
}
