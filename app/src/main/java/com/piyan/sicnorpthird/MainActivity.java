package com.piyan.sicnorpthird;

import android.Manifest;
import java.util.List;
import java.util.ArrayList;
import android.content.pm.PackageManager;
import androidx.core.app.NotificationManagerCompat;
import android.service.notification.NotificationListenerService;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import android.content.res.Configuration;
import androidx.core.app.ActivityCompat;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_PERM = 200;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = getSharedPreferences("sicnorp_prefs", MODE_PRIVATE);

        // Açılış: sayfa belirir, kartlar sırayla yükselir (tema değişince de yumuşak geçer)
        Motion.fadeIn(findViewById(android.R.id.content), 320);
        Motion.stagger((ViewGroup) findViewById(R.id.pageContent));
        for (int id : new int[]{R.id.btnTema, R.id.btnDil, R.id.btnIzinler, R.id.btnErteleme,
                R.id.opt5, R.id.opt10, R.id.opt15, R.id.optOzel, R.id.btnNasil,
                R.id.tvSurum, R.id.navHome, R.id.navCalls}) {
            Motion.pressable(findViewById(id));
        }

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

        findViewById(R.id.btnTema).setOnClickListener(v -> temaDegistir());
        findViewById(R.id.navCalls).setOnClickListener(v -> {
            startActivity(new Intent(this, HistoryActivity.class));
            overridePendingTransition(R.anim.enter_from_right, R.anim.exit_to_left);
        });

        yazilariGuncelle();
    }

    // Kaydedilmiş karanlık/açık seçimi; seçim yoksa telefonun ayarı kullanılır
    static void applyTheme(android.content.Context c) {
        SharedPreferences p = c.getSharedPreferences("sicnorp_prefs", MODE_PRIVATE);
        if (!p.contains("dark")) return;
        AppCompatDelegate.setDefaultNightMode(p.getBoolean("dark", false)
                ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }

    private void temaDegistir() {
        boolean dark = (getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        prefs.edit().putBoolean("dark", !dark).apply();
        applyTheme(this);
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
                .setNeutralButton("Arama ekranı testi", (d, w) -> aramaEkraniTesti())
                .setNegativeButton("Kapat", null)
                .show();
    }

    // Arama sırasındaki ekranı (konuşma ekranı) örnek kişiyle açar
    private void aramaEkraniTesti() {
        if (!android.provider.Settings.canDrawOverlays(this)) {
            Toast.makeText(this, metin("Önce \"Diğer uygulamaların üzerinde göster\" iznini verin",
                    "Allow \"Display over other apps\" first"), Toast.LENGTH_LONG).show();
            return;
        }
        CallSession.startTest(this, "+90 5XX XXX XX XX", "WhatsApp");
    }

    private String metin(String tr, String en) {
        return Dil.t(this, tr, en);
    }

    private void yaz(int id, String text) {
        TextView tv = findViewById(id);
        String eski = tv.getText().toString();
        tv.setText(text);
        // Dil değişince yazı yumuşakça değişir (ilk yüklemede değil)
        if (!eski.isEmpty() && !eski.equals(text)) Motion.changed(tv);
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    private void yazilariGuncelle() {
        yaz(R.id.btnDil, "Diller/Languages");
        yaz(R.id.btnIzinler, metin("İzinleri ver", "Grant permissions"));
        yaz(R.id.btnErteleme, metin("Sicnorp erteleme süresi (dk)", "Sicnorp snooze time (min)"));
        yaz(R.id.btnNasil, metin("nasıl kullanılır?", "how to use?"));
        yaz(R.id.opt5, metin("5dk", "5m"));
        yaz(R.id.opt10, metin("10dk", "10m"));
        yaz(R.id.opt15, metin("15dk", "15m"));
        yaz(R.id.tvSurum, metin("sürüm 3.1 · tanı ve test", "version 3.1 · check and test"));
        yaz(R.id.navHome, metin("Ana sayfa", "Home"));
        yaz(R.id.navCalls, metin("Aramalar", "Calls"));
        findViewById(R.id.btnTema).setContentDescription(
                metin("Karanlık / açık mod", "Dark / light mode"));
        seciliyiGoster();
    }

    // Seçili süre renkli ve kalın görünür
    private void seciliyiGoster() {
        int sure = prefs.getInt("delay_minutes", 5);
        boolean ozel = sure != 5 && sure != 10 && sure != 15;
        isaretle(R.id.opt5, sure == 5);
        isaretle(R.id.opt10, sure == 10);
        isaretle(R.id.opt15, sure == 15);
        isaretle(R.id.optOzel, ozel);
        yaz(R.id.optOzel, ozel ? sure + metin("dk", "m") : metin("özel", "custom"));
    }

    private void isaretle(int id, boolean secili) {
        TextView t = findViewById(id);
        boolean degisti = t.isSelected() != secili;
        t.setSelected(secili);
        t.setTypeface(Typeface.DEFAULT, secili ? Typeface.BOLD : Typeface.NORMAL);
        if (degisti && secili) Motion.pop(t);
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
                        "1. \"İzinleri ver\" düğmesine \"İzinler tamam\" yazana kadar bas.\n"
                                + "2. Erteleme süresini seç.\n"
                                + "3. Arama gelince Reddet, Sicnorp veya Cevapla'yı seç.\n"
                                + "4. Sicnorp aramayı kapatır ve süre dolunca geri arar. "
                                + "Bunun için arayan rehberinde kayıtlı olmalı (yalnızca WhatsApp).",
                        "1. Tap \"Grant permissions\" until it says permissions are set.\n"
                                + "2. Pick a snooze time.\n"
                                + "3. When a call arrives choose Decline, Sicnorp or Answer.\n"
                                + "4. Sicnorp hangs up and calls back when the time is up. "
                                + "The caller must be in your contacts (WhatsApp only)."))
                .setPositiveButton(metin("Tamam", "OK"), null)
                .show();
    }

    private void izinleriVer() {
        List<String> eksik = new ArrayList<>();
        if (checkSelfPermission(Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            eksik.add(Manifest.permission.READ_CONTACTS);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            eksik.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        // Reddedilen izin için sistem tekrar sormaz, o yüzden bir kez isteyip devam et
        if (!eksik.isEmpty() && !prefs.getBoolean("izin_soruldu", false)) {
            prefs.edit().putBoolean("izin_soruldu", true).apply();
            ActivityCompat.requestPermissions(this, eksik.toArray(new String[0]), REQ_PERM);
            return;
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

        if (!Settings.canDrawOverlays(this)) {
            toast(metin("Geri arama için \"Diğer uygulamaların üzerinde göster\" iznini aç",
                    "Allow \"Display over other apps\" for call back"));
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:" + getPackageName())));
            return;
        }

        if (!eksik.isEmpty()) {
            toast(metin("Uygulama ayarlarından rehber ve bildirim iznini aç",
                    "Allow contacts and notifications in app settings"));
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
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