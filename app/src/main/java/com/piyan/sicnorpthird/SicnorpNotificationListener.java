 package com.piyan.sicnorpthird;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.widget.RemoteViews;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SicnorpNotificationListener extends NotificationListenerService {

    private static final String CHANNEL_ID = "sicnorp_calls_v2";
    public static final int NOTIF_ID = 1001;

    public static String callKey;
    public static String caller;
    public static String info;
    public static String appName;
    public static Bitmap photo;
    public static PendingIntent answerIntent;
    public static PendingIntent declineIntent;
    public static boolean connected;

    // ---------- kayıt ----------

    static void record(Context ctx, String msg) {
        try {
            SharedPreferences sp = ctx.getSharedPreferences("sicnorp_log", 0);
            String ts = new SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new Date());
            String line = ts + " " + msg + "\n" + sp.getString("log", "");
            if (line.length() > 3000) line = line.substring(0, 3000);
            sp.edit().putString("log", line).apply();
        } catch (Exception ignored) {
        }
    }

    private void record(String msg) {
        record(this, msg);
    }

    // ---------- uygulama adı ----------

    private String appNameOf(String pkg) {
        if (pkg == null) return null;
        switch (pkg) {
            case "com.whatsapp":
            case "com.whatsapp.w4b":
                return "WhatsApp";
            case "org.telegram.messenger":
            case "org.telegram.messenger.web":
            case "org.telegram.plus":
                return "Telegram";
            case "com.instagram.android":
                return "Instagram";
            case "com.facebook.orca":
            case "com.facebook.mlite":
                return "Messenger";
            case "com.google.android.apps.messaging":
            case "com.samsung.android.messaging":
            case "com.android.mms":
                return "SMS";
            case "com.google.android.dialer":
            case "com.android.dialer":
            case "com.samsung.android.dialer":
            case "com.android.incallui":
                return "Telefon";
            case "com.skype.raider":
                return "Skype";
            case "com.microsoft.teams":
                return "Teams";
            case "us.zoom.videomeetings":
                return "Zoom";
            case "com.google.android.talk":
                return "Meet";
            case "com.discord":
                return "Discord";
            case "com.viber.voip":
                return "Viber";
            case "jp.naver.line.android":
                return "LINE";
            case "com.tencent.mm":
                return "WeChat";
            case "com.snapchat.android":
                return "Snapchat";
            case "com.twitter.android":
            case "com.x.android":
                return "X";
            case "com.linkedin.android":
                return "LinkedIn";
            default:
                return null;
        }
    }

    // ---------- yardımcılar ----------

    private PendingIntent fromExtras(Bundle b, String key) {
        if (b == null) return null;
        try {
            Object o = b.getParcelable(key);
            if (o instanceof PendingIntent) return (PendingIntent) o;
        } catch (Exception ignored) {
        }
        return null;
    }

    private Bitmap toBitmap(Icon icon) {
        if (icon == null) return null;
        try {
            Drawable d = icon.loadDrawable(this);
            if (d == null) return null;
            int size = 256;
            Bitmap src = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            d.setBounds(0, 0, size, size);
            d.draw(new Canvas(src));

            Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setShader(new BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
            Canvas c = new Canvas(out);
            float r = size / 2f;
            c.drawCircle(r, r, r, paint);
            return out;
        } catch (Exception e) {
            record("Fotoğraf okunamadı: " + e);
            return null;
        }
    }

    private static void createChannel(Context ctx) {
        NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "Sicnorp aramaları", NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Sicnorp arama bildirimleri");
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setLockscreenVisibility(1);
        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm != null) nm.createNotificationChannel(ch);
    }

    // ---------- PendingIntent ----------

    private static PendingIntent openScreen(Context ctx, int requestCode, String command) {
        Intent i = new Intent(ctx, InCallUiActivity.class);
        i.putExtra("command", command);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(ctx, requestCode, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    // ---------- arama ekranı ----------

    private static void openCallScreen(Context ctx) {
        try {
            if (!Settings.canDrawOverlays(ctx)) {
                record(ctx, "Ekran açılamadı: \"Diğer uygulamaların üzerinde göster\" izni yok");
                return;
            }
            Intent i = new Intent(ctx, InCallUiActivity.class);
            i.putExtra("command", "show");
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
            record(ctx, "Arama ekranı açma isteği gönderildi");
        } catch (Exception e) {
            record(ctx, "Ekran açılamadı: " + e);
        }
    }

    // ---------- bildirim ----------

    private static void showSicnorpNotification(Context ctx) {
        try {
            createChannel(ctx);
            PendingIntent show = openScreen(ctx, 0, "show");

            RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.notif_call);
            rv.setTextViewText(R.id.nName, caller);
            rv.setTextViewText(R.id.nReddet, Dil.t(ctx, "REDDET", "DECLINE"));
            rv.setTextViewText(R.id.nCevapla, Dil.t(ctx, "CEVAPLA", "ANSWER"));
            rv.setTextViewText(R.id.nInfo, (info == null || info.isEmpty()) ? appName : info);
            if (photo != null) rv.setImageViewBitmap(R.id.nPhoto, photo);

            rv.setOnClickPendingIntent(R.id.nReddet, openScreen(ctx, 1, "decline"));
            rv.setOnClickPendingIntent(R.id.nSicnorp, openScreen(ctx, 2, "sicnorp"));
            rv.setOnClickPendingIntent(R.id.nCevapla, openScreen(ctx, 3, "answer"));

            NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_phone_up)
                    .setContentTitle(caller)
                    .setContentText(Dil.t(ctx, "Sicnorp araması — dokun", "Sicnorp call — tap"))
                    .setStyle(new NotificationCompat.DecoratedCustomViewStyle())
                    .setCustomHeadsUpContentView(rv)
                    .setCustomBigContentView(rv)
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_CALL)
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setFullScreenIntent(show, true)
                    .setContentIntent(show)
                    .setOnlyAlertOnce(true)
                    .setOngoing(true)
                    .setTimeoutAfter(60000);

            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm != null) nm.notify(NOTIF_ID, b.build());

            if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) {
                record(ctx, "Sicnorp bildirimleri kapalı, bildirim gösterilemedi");
            }
        } catch (Exception e) {
            record(ctx, "Bildirim gösterilemedi: " + e);
        }
    }

    private void endCall() {
        callKey = null;
        answerIntent = null;
        declineIntent = null;
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.cancel(NOTIF_ID);
        } catch (Exception ignored) {
        }
        InCallUiActivity.close();
    }

    // ---------- test ----------

    public static void showTest(Context ctx) {
        callKey = "test";
        caller = "+90 5XX XXX XX XX";
        info = Dil.t(ctx, "Gelen sesli arama (test)", "Incoming voice call (test)");
        appName = "WhatsApp";
        photo = null;
        answerIntent = null;
        declineIntent = null;
        showSicnorpNotification(ctx);
        openCallScreen(ctx);
    }

    // ---------- listener ----------

    @Override
    public void onListenerConnected() {
        connected = true;
        try {
            StatusBarNotification[] active = getActiveNotifications();
            if (active != null) {
                for (StatusBarNotification sbn : active) {
                    onNotificationPosted(sbn);
                }
            }
        } catch (Exception e) {
            record("Aktif bildirimler okunamadı: " + e);
        }
    }

    @Override
    public void onListenerDisconnected() {
        connected = false;
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        if (sbn != null && sbn.getKey().equals(callKey)) {
            endCall();
        }
        if (sbn != null) CallSession.removed(this, sbn.getKey());
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (sbn == null) return;

        String label = appNameOf(sbn.getPackageName());
        if (label == null) return;

        Notification n = sbn.getNotification();
        if (n == null) return;

        Bundle extras = n.extras;
        PendingIntent answer = fromExtras(extras, "android.answerIntent");
        PendingIntent decline = fromExtras(extras, "android.declineIntent");

        // düğme başlıklarını topla ve cevapla/reddet niyetlerini bul
        StringBuilder buttons = new StringBuilder();
        if (n.actions != null) {
            for (Notification.Action a : n.actions) {
                if (a == null || a.title == null || a.actionIntent == null) continue;
                buttons.append('[').append(a.title).append(']');
                String tr = a.title.toString().toLowerCase(new Locale("tr"));
                String en = a.title.toString().toLowerCase(Locale.ROOT);
                if (tr.contains("mesaj") || en.contains("message")) continue;
                if (answer == null && (tr.contains("cevapla")
                        || tr.contains("kabul") || en.contains("answer") || en.contains("accept"))) {
                    answer = a.actionIntent;
                } else if (decline == null && (tr.contains("reddet") || en.contains("decline")
                        || en.contains("reject"))) {
                    decline = a.actionIntent;
                }
            }
        }

        CharSequence titleCs = extras != null ? extras.getCharSequence("android.title") : null;
        CharSequence textCs = extras != null ? extras.getCharSequence("android.text") : null;
        String text = textCs == null ? "" : textCs.toString();
        String textTr = text.toLowerCase(new Locale("tr"));
        String textEn = text.toLowerCase(Locale.ROOT);

        boolean categoryCall = "call".equals(n.category);
        int callType = extras != null ? extras.getInt("android.callType", 0) : 0;
        boolean incomingType = callType == 1;

        // Konuşma sürerken WhatsApp'ın "devam ediyor" bildirimi: sayaç ve kapatma düğmesi
        boolean ongoing = (n.flags & Notification.FLAG_ONGOING_EVENT) != 0;
        if ("WhatsApp".equals(label) && ongoing && answer == null && decline == null
                && callType != 1 && !textTr.contains("gelen") && !textEn.contains("incoming")
                && (categoryCall || callType == 2 || textTr.contains("arama") || textEn.contains("call"))) {
            PendingIntent hang = null;
            if (n.actions != null) {
                for (Notification.Action a : n.actions) {
                    if (a == null || a.title == null || a.actionIntent == null) continue;
                    String title = a.title.toString();
                    String t = title.toLowerCase(new Locale("tr")) + " " + title.toLowerCase(Locale.ROOT);
                    if (t.contains("kapat") || t.contains("sonland") || t.contains("bitir")
                            || t.contains("hang") || t.contains("end call")) {
                        hang = a.actionIntent;
                        break;
                    }
                }
            }
            CharSequence ongoingTitle = extras != null ? extras.getCharSequence("android.title") : null;
            String who = ongoingTitle != null && !"WhatsApp".equals(ongoingTitle.toString())
                    ? ongoingTitle.toString() : caller;
            CallSession.begin(this, sbn.getKey(), who == null ? "Bilinmeyen" : who, label, hang);
            record(label + " | devam eden arama | kapatma düğmesi=" + (hang != null)
                    + " | kategori=" + n.category + " | tür=" + callType);
            return;
        }

        boolean gelen = categoryCall && (incomingType
                || answer != null
                || decline != null
                || textTr.contains("gelen")
                || textEn.contains("incoming"));

        // çağrı değilse sessizce çık (sadece log)
        if (!categoryCall && answer == null && decline == null) {
            return;
        }

        record(label + " | kategori=" + n.category + " | tür=" + callType
                + " | düğmeler=" + buttons + " | cevapla=" + (answer != null)
                + " | reddet=" + (decline != null) + " | gelen=" + gelen
                + " | fotoğraf=" + (n.getLargeIcon() != null));

        if (!gelen) {
            if (sbn.getKey().equals(callKey)) endCall();
            return;
        }

        boolean isNew = !sbn.getKey().equals(callKey);
        callKey = sbn.getKey();
        caller = titleCs == null ? "Bilinmeyen" : titleCs.toString();
        info = text;
        appName = label;
        photo = toBitmap(n.getLargeIcon());
        answerIntent = answer;
        declineIntent = decline;
        if (answer == null) {
            answerIntent = n.fullScreenIntent != null ? n.fullScreenIntent : n.contentIntent;
        }

        showSicnorpNotification(this);
        if (isNew) openCallScreen(this);
    }
}