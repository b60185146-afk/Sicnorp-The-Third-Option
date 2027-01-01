package com.piyan.sicnorpthird;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.provider.ContactsContract;

/** Konuşmadaki arama: başlangıç zamanı (sayaç), kapatma düğmesi ve kişi bilgisi. */
final class CallSession {

    private static final String PREFS = "sicnorp_call";

    static boolean active;
    static String key;
    static String caller;
    static String app;
    static long startMs;
    static PendingIntent hangUp;
    // Tanı ekranındaki test araması: gerçek arama değildir, kapatma yalnızca ekranı kapatır
    static boolean test;

    static void startTest(Context c, String who, String appName) {
        active = true;
        test = true;
        startMs = System.currentTimeMillis();
        key = "test-call";
        caller = who;
        app = appName;
        hangUp = null;
        OngoingOverlay.show(c);
    }

    static void begin(Context c, String newKey, String who, String appName, PendingIntent hang) {
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        if (!active) {
            active = true;
            // Süreç yeniden başladıysa kaydedilen başlangıç zamanı kullanılır
            long saved = p.getLong("start", 0);
            startMs = saved > 0 ? saved : System.currentTimeMillis();
            p.edit().putLong("start", startMs).apply();
        }
        test = false;
        key = newKey;
        caller = who;
        app = appName;
        if (hang != null) hangUp = hang;
        OngoingOverlay.show(c);
    }

    // WhatsApp güncelleyince anahtar değişebilir; yalnızca güncel bildirim kalkınca biter
    static void removed(Context c, String removedKey) {
        if (active && removedKey != null && removedKey.equals(key)) end(c);
    }

    static void end(Context c) {
        active = false;
        test = false;
        key = null;
        hangUp = null;
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply();
        OngoingOverlay.hide();
    }

    // Kişinin rehberdeki numarası; bulunamazsa boş
    static String number(Context c) {
        if (caller == null
                || c.checkSelfPermission(Manifest.permission.READ_CONTACTS)
                        != PackageManager.PERMISSION_GRANTED) {
            return "";
        }
        try (Cursor cur = c.getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + "=?",
                new String[]{caller}, null)) {
            if (cur != null && cur.moveToFirst() && cur.getString(0) != null) {
                return cur.getString(0);
            }
        } catch (RuntimeException ignored) {
        }
        return "";
    }
}
