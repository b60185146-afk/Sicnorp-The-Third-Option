package com.piyan.sicnorpthird;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import androidx.core.app.NotificationCompat;

/** Süre dolunca WhatsApp üzerinden geri arar. */
public class Callback extends BroadcastReceiver {

    private static final String CHANNEL_ID = "sicnorp_callback";
    private static final String VOIP = "vnd.android.cursor.item/vnd.com.whatsapp.voip.call";

    static long schedule(Context c, String app, String caller) {
        if (!"WhatsApp".equals(app)) {
            toast(c, Dil.t(c, "Geri arama şimdilik sadece WhatsApp için",
                    "Call back only works with WhatsApp for now"));
            return -1;
        }
        if (c.checkSelfPermission(Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            toast(c, Dil.t(c, "Geri arama için rehber izni ver",
                    "Allow contacts access for call back"));
            return -1;
        }
        long dataId = findCall(c, caller);
        if (dataId < 0) {
            toast(c, caller + Dil.t(c, " rehberde bulunamadı, geri aranamayacak",
                    " is not in your contacts, cannot call back"));
            return -1;
        }

        int minutes = c.getSharedPreferences("sicnorp_prefs", Context.MODE_PRIVATE)
                .getInt("delay_minutes", 5);
        Intent i = new Intent(c, Callback.class);
        i.putExtra("dataId", dataId);
        i.putExtra("caller", caller);
        PendingIntent pi = PendingIntent.getBroadcast(c, (int) dataId, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        long at = System.currentTimeMillis() + minutes * 60_000L;
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
        pendingPrefs(c).edit().putString(String.valueOf(dataId), at + "|" + caller).apply();
        toast(c, minutes + Dil.t(c, " dakika sonra geri aranacak: ",
                " min until calling back: ") + caller);
        return at;
    }

    static final class Pending {
        long dataId;
        long at;
        String caller;
    }

    private static android.content.SharedPreferences pendingPrefs(Context c) {
        return c.getSharedPreferences("sicnorp_pending", Context.MODE_PRIVATE);
    }

    static List<Pending> pending(Context c) {
        List<Pending> list = new ArrayList<>();
        for (Map.Entry<String, ?> e : pendingPrefs(c).getAll().entrySet()) {
            String[] parts = String.valueOf(e.getValue()).split("\\|", 2);
            Pending p = new Pending();
            p.dataId = Long.parseLong(e.getKey());
            p.at = Long.parseLong(parts[0]);
            p.caller = parts[1];
            // Telefon yeniden başlarsa alarm silinir; eski kaydı gösterme
            if (p.at < System.currentTimeMillis() - 15 * 60_000L) {
                pendingPrefs(c).edit().remove(e.getKey()).apply();
            } else {
                list.add(p);
            }
        }
        list.sort((a, b) -> Long.compare(a.at, b.at));
        return list;
    }

    static void cancel(Context c, long dataId) {
        PendingIntent pi = PendingIntent.getBroadcast(c, (int) dataId,
                new Intent(c, Callback.class),
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi != null) c.getSystemService(AlarmManager.class).cancel(pi);
        pendingPrefs(c).edit().remove(String.valueOf(dataId)).apply();
    }

    static void now(Context c, Pending p) {
        cancel(c, p.dataId);
        Intent i = new Intent(c, Callback.class);
        i.putExtra("dataId", p.dataId);
        i.putExtra("caller", p.caller);
        c.sendBroadcast(i);
    }

    // Rehberdeki "WhatsApp sesli arama" kaydını isimden veya numaradan bulur
    private static long findCall(Context c, String caller) {
        long id = query(c, ContactsContract.Data.DISPLAY_NAME + "=?", caller);
        if (id >= 0) return id;

        // Büyük/küçük harf ve baştaki-sondaki boşluk farkını yok say
        String wanted = caller.trim().toLowerCase(Locale.ROOT);
        try (Cursor cur = c.getContentResolver().query(ContactsContract.Data.CONTENT_URI,
                new String[]{ContactsContract.Data.CONTACT_ID, ContactsContract.Data.DISPLAY_NAME},
                ContactsContract.Data.MIMETYPE + "=?", new String[]{VOIP}, null)) {
            while (cur != null && cur.moveToNext()) {
                String name = cur.getString(1);
                if (name != null && name.trim().toLowerCase(Locale.ROOT).equals(wanted)) {
                    long found = query(c, ContactsContract.Data.CONTACT_ID + "=?", cur.getString(0));
                    if (found >= 0) return found;
                }
            }
        }

        // Ad eşleşmezse ve metin bir numaraysa numaradan bul
        if (!caller.matches("[+0-9 ()\\-\\u00a0\\u200e\\u202a\\u202c]+")) return -1;
        Uri lookup = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(caller.replaceAll("[^+0-9]", "")));
        try (Cursor cur = c.getContentResolver().query(lookup,
                new String[]{ContactsContract.PhoneLookup._ID}, null, null, null)) {
            if (cur != null && cur.moveToFirst()) {
                return query(c, ContactsContract.Data.CONTACT_ID + "=?", cur.getString(0));
            }
        }
        return -1;
    }

    private static long query(Context c, String where, String arg) {
        try (Cursor cur = c.getContentResolver().query(ContactsContract.Data.CONTENT_URI,
                new String[]{ContactsContract.Data._ID},
                ContactsContract.Data.MIMETYPE + "=? AND " + where,
                new String[]{VOIP, arg}, null)) {
            return cur != null && cur.moveToFirst() ? cur.getLong(0) : -1;
        }
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        long dataId = intent.getLongExtra("dataId", -1);
        String caller = intent.getStringExtra("caller");
        if (dataId < 0) return;
        pendingPrefs(c).edit().remove(String.valueOf(dataId)).apply();

        CallHistory.add(c, caller, "WhatsApp", CallHistory.CALLBACK);

        Intent call = new Intent(Intent.ACTION_VIEW);
        call.setDataAndType(Uri.withAppendedPath(
                ContactsContract.Data.CONTENT_URI, String.valueOf(dataId)), VOIP);
        call.setPackage("com.whatsapp");
        call.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        // Her durumda bir bildirim: arama kendiliğinden başlamazsa dokununca arar
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL_ID,
                "Sicnorp geri arama", NotificationManager.IMPORTANCE_HIGH));
        PendingIntent tap = PendingIntent.getActivity(c, (int) dataId, call,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            nm.notify((int) dataId + 2000, new NotificationCompat.Builder(c, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_phone_up)
                    .setContentTitle(Dil.t(c, "Geri arama zamanı: ", "Time to call back: ") + caller)
                    .setContentText(Dil.t(c, "Aramak için dokun", "Tap to call"))
                    .setContentIntent(tap)
                    .setAutoCancel(true)
                    .build());
            if (Settings.canDrawOverlays(c)) c.startActivity(call);
        } catch (RuntimeException e) {
            toast(c, Dil.t(c, "Geri arama başlatılamadı", "Could not call back"));
        }
    }

    private static void toast(Context c, String text) {
        Toast.makeText(c.getApplicationContext(), text, Toast.LENGTH_LONG).show();
    }
}
