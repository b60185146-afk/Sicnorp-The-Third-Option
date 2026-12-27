package com.piyan.sicnorpthird;

import android.Manifest;
import androidx.core.app.NotificationManagerCompat;
import android.service.notification.NotificationListenerService;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_PERM = 200;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        getWindow().setNavigationBarColor(Color.parseColor("#05080E"));
        prefs = getSharedPreferences("sicnorp_prefs", MODE_PRIVATE);

        findViewById(R.id.btnDil).setOnClickListener(v -> dilSec());
        findViewById(R.id.btnIzinler).setOnClickListener(v -> izinleriVer());
        findViewById(R.id.btnErteleme).setOnClickListener(v -> toast(
                metin("Seçili süre: ", "Selected delay: ")
                        + prefs.getInt("delay_minutes", 5) + metin(" dk", " min")));
        findViewById(R.id.opt5).setOnClickListener(v -> sureKaydet(5));
        findViewById(R.id.opt10).setOnClickListener(v -> sureKaydet(10));
        findViewById(R.id.opt15).setOnClickListener(v -> sureKaydet(15));
        findViewById(R.id.optOzel).setOnClickListener(v -> ozelSure());
        findViewById(R.id.btnNasil).setOnClickListener(v -> nasilKullanilir());

        findViewById(R.id.tvSurum).setOnClickListener(v -> tani());

        yazilariGuncelle();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Yeniden kurulum veya telefonun kapatması sonrası dinleyiciyi tekrar bağla
        if (isNotificationAccessGranted() && !SicnorpNotificationListener.connected) {
            NotificationListenerService.requestRebind(
                    new ComponentName(this, SicnorpNotificationListener.class));
        }
    }

    private String evetHayir(boolean b) {
        return b ? "EVET" : "HAYIR";
    }

    private void tani() {
        String durum = "Bildirim erişimi: " + evetHayir(isNotificationAccessGranted())
                + "\nDinleyici bağlı: " + evetHayir(SicnorpNotificationListener.connected)
                + "\nBildirim gönderme: "
                + evetHayir(NotificationManagerCompat.from(this).areNotificationsEnabled())
                + "\nTam ekran izni: " + evetHayir(canUseFullScreenIntent())
                + "\n\nSon arama kayıtları:\n"
                + getSharedPreferences("sicnorp_log", MODE_PRIVATE)
                .getString("log", "(henüz arama görülmedi)");
        new AlertDialog.Builder(this)
                .setTitle("Tanı")
                .setMessage(durum)
                .setPositiveButton("Test bildirimi",
                        (d, w) -> SicnorpNotificationListener.showTest(this))
                .setNegativeButton("Kapat", null)
                .show();
    }

    private String metin(String tr, String en) {
        return "en".equals(prefs.getString("lang", "tr")) ? en : tr;
    }

    private void yaz(int id, String text) {
        ((TextView) findViewById(id)).setText(text);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private void yazilariGuncelle() {
        yaz(R.id.btnDil, "Diller/Languages");
        yaz(R.id.btnIzinler, metin("İzinleri ver", "Grant permissions"));
        yaz(R.id.btnErteleme, metin("Sicnorp erteleme süresi (dk)", "Sicnorp snooze time (min)"));
        yaz(R.id.btnNasil, metin("nasıl kullanılır?", "how to use?"));
        yaz(R.id.opt5, metin("5dk", "5min"));
        yaz(R.id.opt10, metin("10dk", "10min"));
        yaz(R.id.opt15, metin("15dk", "15min"));
        seciliyiGoster();
    }

    // Seçili süre kalın ve altı çizili görünür
    private void seciliyiGoster() {
        int sure = prefs.getInt("delay_minutes", 5);
        boolean ozel = sure != 5 && sure != 10 && sure != 15;
        isaretle(R.id.opt5, sure == 5);
        isaretle(R.id.opt10, sure == 10);
        isaretle(R.id.opt15, sure == 15);
        isaretle(R.id.optOzel, ozel);
        yaz(R.id.optOzel, ozel ? sure + metin("dk", "min") : metin("özel", "custom"));
    }

    private void isaretle(int id, boolean secili) {
        TextView t = findViewById(id);
        t.setTypeface(Typeface.SERIF, secili ? Typeface.BOLD : Typeface.NORMAL);
        t.getPaint().setUnderlineText(secili);
        t.invalidate();
    }

    private void sureKaydet(int dakika) {
        prefs.edit().putInt("delay_minutes", dakika).apply();
        seciliyiGoster();
    }

    private void ozelSure() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(4)});
        new AlertDialog.Builder(this)
                .setTitle(metin("Süre (dakika)", "Delay (minutes)"))
                .setView(input)
                .setPositiveButton(metin("Kaydet", "Save"), (d, w) -> {
                    try {
                        int sure = Integer.parseInt(input.getText().toString().trim());
                        sureKaydet(Math.max(1, sure));
                    } catch (NumberFormatException e) {
                        toast(metin("Bir sayı yaz", "Enter a number"));
                    }
                })
                .setNegativeButton(metin("Vazgeç", "Cancel"), null)
                .show();
    }

    private void dilSec() {
        new AlertDialog.Builder(this)
                .setTitle("Diller/Languages")
                .setItems(new String[]{"Türkçe", "English"}, (d, which) -> {
                    prefs.edit().putString("lang", which == 1 ? "en" : "tr").apply();
                    yazilariGuncelle();
                })
                .show();
    }

    private void nasilKullanilir() {
        new AlertDialog.Builder(this)
                .setTitle(metin("Nasıl kullanılır?", "How to use?"))
                .setMessage(metin(
                        "1. \"İzinleri ver\" düğmesine bas ve istenen izinleri aç.\n"
                                + "2. Erteleme süresini seç.\n"
                                + "3. WhatsApp, Telegram veya Instagram araması gelince Sicnorp devreye girer.",
                        "1. Tap \"Grant permissions\" and allow what is asked.\n"
                                + "2. Pick a snooze time.\n"
                                + "3. Sicnorp steps in when a WhatsApp, Telegram or Instagram call arrives."))
                .setPositiveButton(metin("Tamam", "OK"), null)
                .show();
    }

    private void izinleriVer() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_PERM);
        }

        if (!isNotificationAccessGranted()) {
            toast(metin("Sicnorp'un bildirimleri okuyabilmesi için izin açman gerekiyor",
                    "Allow Sicnorp to read notifications"));
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
            return;
        }

        if (!canUseFullScreenIntent()) {
            toast(metin("Tam ekran arama için izin açman gerekiyor",
                    "Allow full screen calls"));
            startActivity(new Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:" + getPackageName())));
            return;
        }

        toast(metin("İzinler tamam", "Permissions are set"));
    }

    private boolean isNotificationAccessGranted() {
        String enabled = Settings.Secure.getString(
                getContentResolver(), "enabled_notification_listeners");
        return enabled != null && enabled.contains(getPackageName());
    }

    private boolean canUseFullScreenIntent() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return getSystemService(android.app.NotificationManager.class)
                    .canUseFullScreenIntent();
        }
        return true;
    }
}