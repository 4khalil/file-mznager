package com.example.ripplefiles;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.*;
import android.view.Gravity;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import java.util.*;
import java.util.concurrent.Executors;

public class StorageAnalysisActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        float dd = getResources().getDisplayMetrics().density;
        int p = (int) (20 * dd);
        ScrollView sv = new ScrollView(this);
        sv.setFitsSystemWindows(true);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(p, p, p, p);
        sv.addView(box);
        setContentView(sv);

        TextView loading = new TextView(this);
        loading.setText("جارٍ جرد المساحة…");
        loading.setTypeface(Typeface.MONOSPACE);
        loading.setGravity(Gravity.CENTER);
        box.addView(loading);

        Handler ui = new Handler(Looper.getMainLooper());
        Executors.newSingleThreadExecutor().execute(() -> {
            Map<String, Long> acc = new HashMap<>();
            FileUtils.analyze(Environment.getExternalStorageDirectory(), acc);
            List<Map.Entry<String, Long>> rows = new ArrayList<>(acc.entrySet());
            Collections.sort(rows, (x, y) -> Long.compare(y.getValue(), x.getValue()));
            long total = 0;
            for (Map.Entry<String, Long> e : rows) total += e.getValue();
            final long t = Math.max(total, 1);
            ui.post(() -> {
                box.removeAllViews();
                TextView head = new TextView(this);
                head.setTypeface(Style.nameFont(this), Typeface.BOLD);
                head.setTextSize(26);
                head.setText("دفتر المساحة");
                box.addView(head);
                TextView sum = new TextView(this);
                sum.setTypeface(Typeface.MONOSPACE);
                sum.setText("المجموع  " + FileUtils.humanSize(total));
                sum.setPadding(0, 0, 0, p);
                box.addView(sum);

                int i = 0;
                for (Map.Entry<String, Long> e : rows) {
                    TextView tv = new TextView(this);
                    tv.setPadding(0, p / 2, 0, 6);
                    tv.setTypeface(Typeface.MONOSPACE);
                    int pct = (int) (e.getValue() * 100 / t);
                    tv.setText(String.format(Locale.US, "%02d  %s — %s  (%d%%)", i + 1, e.getKey(),
                            FileUtils.humanSize(e.getValue()), pct));
                    ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                    pb.setMax(1000);
                    pb.setProgressTintList(ColorStateList.valueOf(Style.accent(this)));
                    pb.setAlpha(0f);
                    box.addView(tv);
                    box.addView(pb);
                    final int target = (int) (e.getValue() * 1000 / t);
                    ui.postDelayed(() -> { pb.animate().alpha(1f).setDuration(200).start(); pb.setProgress(target, true); }, 120L * i);
                    i++;
                }
            });
        });
    }
}
