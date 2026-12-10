package com.example.ripplefiles;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import androidx.core.graphics.ColorUtils;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.shape.CornerFamily;
import com.google.android.material.shape.ShapeAppearanceModel;

/** إعدادات تصميم Skyline Ledger المخزّنة في SharedPreferences. */
public final class Style {
    private Style() {}
    public static final int DEFAULT_ACCENT = 0xFFC8892B;

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences("prefs", 0); }
    public static int accent(Context c) { return sp(c).getInt("accent", DEFAULT_ACCENT); }
    public static int radius(Context c) { return sp(c).getInt("radius", 14); }
    public static boolean cut(Context c) { return sp(c).getBoolean("cut", true); }
    public static int textSize(Context c) { return sp(c).getInt("text", 16); }

    public static Typeface nameFont(Context c) {
        switch (sp(c).getInt("font", 0)) {
            case 1: return Typeface.SANS_SERIF;
            case 2: return Typeface.MONOSPACE;
            default: return Typeface.SERIF;
        }
    }

    /** بطاقة هندسية: زوايا مقطوعة (أو مستديرة) + إطار بلون التمييز. */
    public static void card(MaterialCardView card, boolean selected) {
        Context c = card.getContext();
        float d = c.getResources().getDisplayMetrics().density;
        float r = radius(c) * d;
        ShapeAppearanceModel.Builder b = ShapeAppearanceModel.builder();
        if (cut(c)) b.setTopRightCorner(CornerFamily.CUT, r).setBottomLeftCorner(CornerFamily.CUT, r);
        else b.setAllCorners(CornerFamily.ROUNDED, r);
        card.setShapeAppearanceModel(b.build());
        int a = accent(c);
        card.setStrokeColor(selected ? a : ColorUtils.setAlphaComponent(a, 70));
        card.setStrokeWidth((int) ((selected ? 2.5f : 1f) * d));
    }
}
