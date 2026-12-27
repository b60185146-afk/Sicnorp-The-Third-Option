package com.piyan.sicnorpthird;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_PERM = 200;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Button btnIzinler = findViewById(R.id.btnIzinler);
        EditText etSure = findViewById(R.id.etSure);

        SharedPreferences prefs = getSharedPreferences("sicnorp_prefs", MODE_PRIVATE);
        int kayitliSure = prefs.getInt("delay_minutes", 5);
        etSure.setText(String.valueOf(kayitliSure));

        btnIzinler.setOnClickListener(v -> {
            String sureStr = etSure.getText().toString().trim();
            int sure = 5;
            try {
                sure = Integer.parseInt(sureStr);
                if (sure < 1) sure = 1;
            } catch (Exception e) {
                sure = 5;
            }
            prefs.edit().putInt("delay_minutes", sure).apply();

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ActivityCompat.requestPermissions(MainActivity.this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_PERM);
            }

            if (!isNotificationAccessGranted()) {
                Toast.makeText(this,
                        "Sicnorp bildirimleri okuyabilmesi için açman gerekiyor",
                        Toast.LENGTH_LONG).show();
                startActivity(new Intent(
                        Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                return;
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    && !canUseFullScreenIntent()) {
                Toast.makeText(this,
                        "Tam ekran arama için izin açman gerekiyor",
                        Toast.LENGTH_LONG).show();
                Intent fs = new Intent(
                        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        Uri.parse("package:" + getPackageName()));
                startActivity(fs);
                return;
            }

            Toast.makeText(this, "İzinler tamam", Toast.LENGTH_SHORT).show();
        });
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