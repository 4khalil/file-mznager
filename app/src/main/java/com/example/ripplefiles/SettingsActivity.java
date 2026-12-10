package com.example.ripplefiles;

import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import com.google.android.material.materialswitch.MaterialSwitch;

public class SettingsActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        SharedPreferences sp = getSharedPreferences("prefs", 0);
        float d = getResources().getDisplayMetrics().density;
        int p = (int) (20 * d);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(p, p, p, p);
        ScrollView sv = new ScrollView(this);
        sv.setFitsSystemWindows(true);
        sv.addView(box);
        setContentView(sv);

        TextView head = new TextView(this);
        head.setText("التخصيص");
        head.setTextSize(28);
        head.setTypeface(Style.nameFont(this), Typeface.BOLD);
        box.addView(head);

        box.addView(label("السمة"));
        RadioGroup rg = new RadioGroup(this);
        int[] modes = {AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES};
        String[] names = {"حسب النظام", "فاتح (ورق)", "داكن (ليل المدينة)"};
        int cur = sp.getInt("night", modes[0]);
        for (int i = 0; i < 3; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(names[i]); rb.setId(1000 + i);
            rb.setChecked(modes[i] == cur);
            rg.addView(rb);
        }
        rg.setOnCheckedChangeListener((g, id) -> {
            int m = modes[id - 1000];
            sp.edit().putInt("night", m).apply();
            AppCompatDelegate.setDefaultNightMode(m);
        });
        box.addView(rg);

        box.addView(label("الخط"));
        RadioGroup fg = new RadioGroup(this);
        String[] fonts = {"Serif (دفتري)", "Sans (حديث)", "Mono (آلي)"};
        int curF = sp.getInt("font", 0);
        for (int i = 0; i < 3; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setText(fonts[i]); rb.setId(2000 + i);
            rb.setChecked(i == curF);
            fg.addView(rb);
        }
        fg.setOnCheckedChangeListener((g, id) -> sp.edit().putInt("font", id - 2000).apply());
        box.addView(fg);

        box.addView(label("زوايا هندسية مقطوعة"));
        MaterialSwitch sw = new MaterialSwitch(this);
        sw.setChecked(Style.cut(this));
        sw.setOnCheckedChangeListener((v, on) -> sp.edit().putBoolean("cut", on).apply());
        box.addView(sw);

        box.addView(label("حجم الزاوية"));
        box.addView(seek(28, Style.radius(this), v -> sp.edit().putInt("radius", v).apply()));

        box.addView(label("حجم الخط"));
        box.addView(seek(10, Style.textSize(this) - 12, v -> sp.edit().putInt("text", v + 12).apply()));

        box.addView(label("لون التمييز"));
        LinearLayout colors = new LinearLayout(this);
        int[] cs = {0xFFC8892B, 0xFF2A9D8F, 0xFFE76F51, 0xFF4C6EF5, 0xFF7B9E3C, 0xFFB5446E};
        for (int c : cs) {
            Button btn = new Button(this);
            btn.setBackgroundColor(c);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams((int) (44 * d), (int) (44 * d));
            lp.setMargins(0, 0, (int) (8 * d), 0);
            btn.setLayoutParams(lp);
            btn.setOnClickListener(v -> sp.edit().putInt("accent", c).apply());
            colors.addView(btn);
        }
        box.addView(colors);
    }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(15);
        t.setTypeface(Typeface.MONOSPACE);
        t.setPadding(0, 40, 0, 8);
        return t;
    }

    private interface OnValue { void on(int v); }

    private SeekBar seek(int max, int value, OnValue cb) {
        SeekBar s = new SeekBar(this);
        s.setMax(max); s.setProgress(value);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int v, boolean user) { if (user) cb.on(v); }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
        return s;
    }
}
