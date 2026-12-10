package com.example.ripplefiles;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import androidx.core.graphics.ColorUtils;
import com.google.android.material.color.MaterialColors;
import java.util.*;

/** أفق مدينة هندسي: مبانٍ تنمو عند الظهور، نوافذ تومض، وبارالاكس مع التمرير. */
public class SkylineView extends View {
    private static final class B { float x, w, h; int seed; }

    private final List<B> far = new ArrayList<>(), near = new ArrayList<>();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private float grow, phase, parallax;
    private ValueAnimator growAnim, twinkleAnim;
    private int accent, ink;
    private Shader sky;

    public SkylineView(Context c, AttributeSet a) {
        super(c, a);
        d = c.getResources().getDisplayMetrics().density;
        gen(far, 11, 0.30f, 0.66f, 0.05f, 0.11f);
        gen(near, 23, 0.18f, 0.52f, 0.07f, 0.14f);
        refreshColors();
    }

    private void gen(List<B> l, long seed, float hmin, float hmax, float wmin, float wmax) {
        Random r = new Random(seed);
        float x = 0;
        while (x < 0.999f) {
            B b = new B();
            b.x = x;
            b.w = Math.min(wmin + r.nextFloat() * (wmax - wmin), 1f - x);
            b.h = hmin + r.nextFloat() * (hmax - hmin);
            b.seed = r.nextInt(1 << 20);
            l.add(b);
            x += b.w;
        }
    }

    public void refreshColors() {
        accent = Style.accent(getContext());
        ink = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface, Color.BLACK);
        if (getHeight() > 0) onSizeChanged(getWidth(), getHeight(), 0, 0);
        invalidate();
    }

    public void addParallax(float dx) { parallax += dx; invalidate(); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        sky = new LinearGradient(0, 0, 0, h, ColorUtils.setAlphaComponent(accent, 70),
                ColorUtils.setAlphaComponent(accent, 0), Shader.TileMode.CLAMP);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        growAnim = ValueAnimator.ofFloat(0f, 1f);
        growAnim.setDuration(1200);
        growAnim.setInterpolator(new DecelerateInterpolator());
        growAnim.addUpdateListener(a -> { grow = (float) a.getAnimatedValue(); invalidate(); });
        growAnim.start();
        twinkleAnim = ValueAnimator.ofFloat(0f, (float) (2 * Math.PI));
        twinkleAnim.setDuration(6000);
        twinkleAnim.setRepeatCount(ValueAnimator.INFINITE);
        twinkleAnim.setInterpolator(new LinearInterpolator());
        twinkleAnim.addUpdateListener(a -> { phase = (float) a.getAnimatedValue(); invalidate(); });
        twinkleAnim.start();
    }

    @Override protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (growAnim != null) growAnim.cancel();
        if (twinkleAnim != null) twinkleAnim.cancel();
    }

    @Override protected void onDraw(Canvas cv) {
        float W = getWidth(), H = getHeight();
        p.setShader(sky);
        cv.drawRect(0, 0, W, H, p);
        p.setShader(null);
        layer(cv, far, parallax * 0.4f, ColorUtils.setAlphaComponent(accent, 60), false);
        layer(cv, near, parallax, ColorUtils.setAlphaComponent(ink, 38), true);

        // خط الدفتر + علامات القياس
        p.setColor(ColorUtils.setAlphaComponent(accent, 200));
        cv.drawRect(0, H - 1.5f * d, W, H, p);
        p.setColor(ColorUtils.setAlphaComponent(ink, 50));
        for (float x = 0; x < W; x += 24 * d) cv.drawRect(x, H - 6 * d, x + 1 * d, H - 1.5f * d, p);
    }

    private void layer(Canvas cv, List<B> l, float par, int color, boolean windows) {
        float W = getWidth(), H = getHeight();
        float off = ((par % W) + W) % W;
        for (int rep = -1; rep <= 0; rep++) {
            for (int i = 0; i < l.size(); i++) {
                B b = l.get(i);
                float t = Math.max(0f, Math.min(1f, grow * 1.5f - (i / (float) l.size()) * 0.5f));
                float prog = 1f - (1f - t) * (1f - t) * (1f - t);
                float left = b.x * W + off + rep * W;
                float bw = b.w * W;
                if (left > W || left + bw < 0) continue;
                float bh = b.h * H * prog;
                p.setColor(color);
                cv.drawRect(left, H - bh, left + bw - 1.5f * d, H, p);
                if (windows && prog > 0.95f) drawWindows(cv, b, left, bw, bh, H);
            }
        }
    }

    private void drawWindows(Canvas cv, B b, float left, float bw, float bh, float H) {
        int cols = Math.max(1, (int) (bw / (10 * d)));
        int rows = Math.max(1, (int) (bh / (13 * d)) - 1);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int h = (b.seed * 31 + r * 17 + c * 7) & 0xff;
                if (h % 3 != 0) continue;
                float a = 0.5f + 0.5f * (float) Math.sin(phase + h);
                p.setColor(ColorUtils.setAlphaComponent(accent, (int) (50 + 170 * a)));
                float x = left + (c + 0.5f) * (bw / cols) - 1.5f * d;
                float y = H - bh + (r + 0.6f) * 13 * d;
                cv.drawRect(x, y, x + 3 * d, y + 4 * d, p);
            }
        }
    }
}
