package com.piyan.sicnorpthird;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Sicnorp'un kendi arama geçmişi ve bekleyen geri aramalar. */
public class HistoryActivity extends AppCompatActivity {

    private static final class Call {
        String name;
        String app;
        String action;
        long date;
        int count = 1;
    }

    private final List<Call> all = new ArrayList<>();
    private final List<Call> shown = new ArrayList<>();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final CallAdapter adapter = new CallAdapter();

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
                (parent, view, position, id) -> details(shown.get(position)));
        Motion.pressable(findViewById(R.id.navHome));
        Motion.pressable(findViewById(R.id.navCalls));
        findViewById(R.id.navHome).setOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.enter_from_left, R.anim.exit_to_right);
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
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(R.anim.enter_from_left, R.anim.exit_to_right);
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

    private String t(String tr, String en) {
        return Dil.t(this, tr, en);
    }

    private void set(int id, String text) {
        ((TextView) findViewById(id)).setText(text);
    }

    private void load() {
        all.clear();
        Call last = null;
        for (CallHistory.Entry e : CallHistory.all(this)) {
            // Art arda aynı kişiyle aynı işlem tek satır: "Ad (2)"
            if (last != null && last.name.equals(e.name) && last.action.equals(e.action)) {
                last.count++;
                continue;
            }
            last = new Call();
            last.name = e.name;
            last.app = e.app;
            last.action = e.action;
            last.date = e.date;
            all.add(last);
        }
        filter();
    }

    private String actionOf(Call c) {
        switch (c.action) {
            case "answer": return t("Cevaplandı", "Answered");
            case "decline": return t("Reddedildi", "Declined");
            case "sicnorp": return "Sicnorp";
            default: return t("Geri arama", "Call back");
        }
    }

    private void filter() {
        String q = ((EditText) findViewById(R.id.etAra)).getText().toString()
                .trim().toLowerCase(Locale.getDefault());
        shown.clear();
        for (Call c : all) {
            if (q.isEmpty() || c.name.toLowerCase(Locale.getDefault()).contains(q)) {
                shown.add(c);
            }
        }
        adapter.notifyDataSetChanged();
        TextView empty = findViewById(R.id.tvBos);
        empty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
        empty.setText(t("Arama yok", "No calls"));
    }

    private void showPending() {
        List<Callback.Pending> list = Callback.pending(this);
        View pendingBox = findViewById(R.id.pendingBox);
        boolean wasHidden = pendingBox.getVisibility() != View.VISIBLE;
        pendingBox.setVisibility(list.isEmpty() ? View.GONE : View.VISIBLE);
        if (!list.isEmpty() && wasHidden) Motion.fadeIn(pendingBox, 300);
        LinearLayout box = findViewById(R.id.pendingList);
        while (box.getChildCount() > list.size()) box.removeViewAt(box.getChildCount() - 1);
        while (box.getChildCount() < list.size()) {
            getLayoutInflater().inflate(R.layout.row_pending, box);
            View added = box.getChildAt(box.getChildCount() - 1);
            Motion.pressable(added.findViewById(R.id.pNow));
            Motion.pressable(added.findViewById(R.id.pCancel));
            Motion.rise(added, 0);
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
                .setTitle(c.name)
                .setMessage(actionOf(c) + " · " + c.app
                        + "\n" + DateFormat.getMediumDateFormat(this).format(d)
                        + " " + DateFormat.getTimeFormat(this).format(d))
                .setPositiveButton(t("Tamam", "OK"), null)
                .show();
    }

    private class CallAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int i) { return shown.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View row, ViewGroup parent) {
            if (row == null) {
                row = getLayoutInflater().inflate(R.layout.row_call, parent, false);
                // Yeni satırlar sırayla yükselir, dokunulunca hafifçe küçülür
                Motion.rise(row, Math.min(i, 8) * 35L);
                Motion.pressable(row.findViewById(R.id.rInfo));
            }
            Call c = shown.get(i);
            ImageView image = row.findViewById(R.id.rIcon);
            boolean sicnorp = c.action.equals("sicnorp");
            image.setImageResource(sicnorp ? R.drawable.ic_phone_up
                    : c.action.equals("answer") ? R.drawable.ic_in
                    : c.action.equals("decline") ? R.drawable.ic_missed
                    : R.drawable.ic_out);
            // Sicnorp satırı: mor, ters çevrilmiş ahize
            image.setScaleX(sicnorp ? -1 : 1);
            image.setImageTintList(sicnorp
                    ? android.content.res.ColorStateList.valueOf(getColor(R.color.accent)) : null);
            ((TextView) row.findViewById(R.id.rName))
                    .setText(c.name + (c.count > 1 ? " (" + c.count + ")" : ""));
            ((TextView) row.findViewById(R.id.rNumber)).setText(actionOf(c) + " · " + c.app);
            ((TextView) row.findViewById(R.id.rTime)).setText(timeOf(c.date));
            View info = row.findViewById(R.id.rInfo);
            info.setContentDescription(t("Bilgi", "Info"));
            info.setOnClickListener(v -> details(c));
            return row;
        }
    }
}
