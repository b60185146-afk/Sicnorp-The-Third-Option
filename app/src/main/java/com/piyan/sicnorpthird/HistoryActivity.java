package com.piyan.sicnorpthird;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.CallLog;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.text.format.DateUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Telefonun arama kaydı ve bekleyen Sicnorp geri aramaları. */
public class HistoryActivity extends AppCompatActivity {

    private static final int REQ_LOG = 300;

    private static final class Call {
        String name;
        String number;
        int type;
        long date;
        long seconds;
        int count = 1;
    }

    private final List<Call> all = new ArrayList<>();
    private final List<Call> shown = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final CallAdapter adapter = new CallAdapter();
    private boolean loaded;

    // Kalan süre her saniye güncellenir
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            showPending();
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        MainActivity.applyTheme(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        ((ListView) findViewById(R.id.lvCalls)).setAdapter(adapter);
        ((ListView) findViewById(R.id.lvCalls)).setOnItemClickListener(
                (parent, view, position, id) -> open(new Intent(Intent.ACTION_DIAL,
                        Uri.fromParts("tel", shown.get(position).number, null))));
        findViewById(R.id.fabDial).setOnClickListener(v -> open(new Intent(Intent.ACTION_DIAL)));
        findViewById(R.id.navHome).setOnClickListener(v -> {
            finish();
            overridePendingTransition(0, 0);
        });
        findViewById(R.id.tvBos).setOnClickListener(v -> {
            if (!allowed()) {
                open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            }
        });

        EditText search = findViewById(R.id.etAra);
        search.setHint(t("Ara", "Search"));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { filter(); }
            @Override public void afterTextChanged(Editable s) { }
        });

        set(R.id.navHome, t("Ana sayfa", "Home"));
        set(R.id.navCalls, t("Aramalar", "Calls"));
        set(R.id.tvPending, t("Zamanda yolculukta", "In transit through time"));

        if (!allowed() && savedInstanceState == null) {
            requestPermissions(new String[]{Manifest.permission.READ_CALL_LOG}, REQ_LOG);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.post(tick);
        load();
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        load();
    }

    private String t(String tr, String en) {
        return Dil.t(this, tr, en);
    }

    private void set(int id, String text) {
        ((TextView) findViewById(id)).setText(text);
    }

    private boolean allowed() {
        return checkSelfPermission(Manifest.permission.READ_CALL_LOG)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (RuntimeException e) {
            Toast.makeText(this, t("Bunu açacak uygulama yok", "No app can open this"),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void load() {
        loaded = false;
        if (!allowed()) {
            all.clear();
            loaded = true;
            filter();
            return;
        }
        new Thread(() -> {
            List<Call> result = new ArrayList<>();
            try (Cursor c = getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER,
                            CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION},
                    null, null, CallLog.Calls.DATE + " DESC")) {
                Call last = null;
                while (c != null && c.moveToNext() && result.size() < 200) {
                    String number = c.getString(1) == null ? "" : c.getString(1);
                    int type = c.getInt(2);
                    // Art arda aynı kişiyle aynı tür aramalar tek satır: "Ad (2)"
                    if (last != null && last.number.equals(number) && last.type == type) {
                        last.count++;
                        continue;
                    }
                    last = new Call();
                    last.name = c.getString(0);
                    last.number = number;
                    last.type = type;
                    last.date = c.getLong(3);
                    last.seconds = c.getLong(4);
                    result.add(last);
                }
            } catch (RuntimeException e) {
                result.clear();
            }
            runOnUiThread(() -> {
                all.clear();
                all.addAll(result);
                loaded = true;
                filter();
            });
        }).start();
    }

    private String nameOf(Call c) {
        if (c.name != null && !c.name.isEmpty()) return c.name;
        return c.number.isEmpty() ? t("Gizli numara", "Private number") : c.number;
    }

    private void filter() {
        String q = ((EditText) findViewById(R.id.etAra)).getText().toString()
                .trim().toLowerCase(Locale.getDefault());
        shown.clear();
        for (Call c : all) {
            if (q.isEmpty() || nameOf(c).toLowerCase(Locale.getDefault()).contains(q)
                    || c.number.contains(q)) {
                shown.add(c);
            }
        }
        adapter.notifyDataSetChanged();
        TextView empty = findViewById(R.id.tvBos);
        empty.setVisibility(loaded && shown.isEmpty() ? View.VISIBLE : View.GONE);
        empty.setText(!allowed()
                ? t("Arama geçmişi için izin gerekiyor. Ayarları açmak için dokun.",
                        "Call history needs permission. Tap to open settings.")
                : t("Arama yok", "No calls"));
    }

    private void showPending() {
        List<Callback.Pending> list = Callback.pending(this);
        findViewById(R.id.pendingBox).setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
        LinearLayout box = findViewById(R.id.pendingList);
        while (box.getChildCount() > list.size()) box.removeViewAt(box.getChildCount() - 1);
        while (box.getChildCount() < list.size()) {
            getLayoutInflater().inflate(R.layout.row_pending, box);
        }
        for (int i = 0; i < list.size(); i++) {
            Callback.Pending p = list.get(i);
            View row = box.getChildAt(i);
            long left = Math.max(0, (p.at - System.currentTimeMillis()) / 1000);
            ((TextView) row.findViewById(R.id.pName)).setText(p.caller);
            ((TextView) row.findViewById(R.id.pTime)).setText(
                    t("Kalan süre ", "Arrives in ") + DateUtils.formatElapsedTime(left));
            TextView now = row.findViewById(R.id.pNow);
            now.setText(t("Şimdi", "Now"));
            now.setOnClickListener(v -> {
                Callback.now(this, p);
                showPending();
            });
            TextView cancel = row.findViewById(R.id.pCancel);
            cancel.setText(t("İptal", "Cancel"));
            cancel.setOnClickListener(v -> {
                Callback.cancel(this, p.dataId);
                showPending();
            });
        }
    }

    private String timeOf(long date) {
        Date d = new Date(date);
        return DateUtils.isToday(date) ? DateFormat.getTimeFormat(this).format(d)
                : DateFormat.format("dd.MM", d).toString();
    }

    private void details(Call c) {
        Date d = new Date(c.date);
        new AlertDialog.Builder(this)
                .setTitle(nameOf(c))
                .setMessage(c.number
                        + "\n" + DateFormat.getMediumDateFormat(this).format(d)
                        + " " + DateFormat.getTimeFormat(this).format(d)
                        + "\n" + t("Süre: ", "Duration: ")
                        + DateUtils.formatElapsedTime(c.seconds))
                .setPositiveButton(t("Tamam", "OK"), null)
                .show();
    }

    private class CallAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int i) { return shown.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View row, ViewGroup parent) {
            if (row == null) row = getLayoutInflater().inflate(R.layout.row_call, parent, false);
            Call c = shown.get(i);
            boolean missed = c.type == CallLog.Calls.MISSED_TYPE;
            int icon = missed ? R.drawable.ic_missed
                    : c.type == CallLog.Calls.INCOMING_TYPE ? R.drawable.ic_in
                    : c.type == CallLog.Calls.OUTGOING_TYPE ? R.drawable.ic_out
                    : R.drawable.ic_other;
            ((ImageView) row.findViewById(R.id.rIcon)).setImageResource(icon);
            TextView name = row.findViewById(R.id.rName);
            name.setText(nameOf(c) + (c.count > 1 ? " (" + c.count + ")" : ""));
            name.setTextColor(missed ? 0xFFD33A34 : getColor(R.color.ink));
            ((TextView) row.findViewById(R.id.rNumber)).setText(c.number);
            ((TextView) row.findViewById(R.id.rTime)).setText(timeOf(c.date));
            View message = row.findViewById(R.id.rMessage);
            message.setContentDescription(t("Mesaj", "Message"));
            message.setOnClickListener(v -> open(new Intent(Intent.ACTION_SENDTO,
                    Uri.fromParts("smsto", c.number, null))));
            View info = row.findViewById(R.id.rInfo);
            info.setContentDescription(t("Bilgi", "Info"));
            info.setOnClickListener(v -> details(c));
            return row;
        }
    }
}
