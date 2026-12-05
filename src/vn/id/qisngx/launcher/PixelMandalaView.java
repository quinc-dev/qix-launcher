package vn.id.qisngx.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class PixelMandalaView extends View {
    private final Paint pixelPaint = new Paint();
    private final Paint dimPixelPaint = new Paint();
    private final Paint accentPaint = new Paint();

    private int batteryPct = 100;
    private boolean isCharging = false;
    private float phase = 0f;
    private ValueAnimator animator;

    public PixelMandalaView(Context context) {
        super(context);
        init();
    }

    public PixelMandalaView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        pixelPaint.setStyle(Paint.Style.FILL);
        pixelPaint.setColor(0xFFF4F4F5);

        dimPixelPaint.setStyle(Paint.Style.FILL);
        dimPixelPaint.setColor(0xFF1F1F24);

        accentPaint.setStyle(Paint.Style.FILL);
        accentPaint.setColor(0xFFEF4444);
    }

    public void setBatteryPct(int pct) {
        this.batteryPct = Math.max(0, Math.min(100, pct));
        invalidate();
    }

    public void setCharging(boolean charging) {
        if (this.isCharging != charging) {
            this.isCharging = charging;
            accentPaint.setColor(charging ? 0xFF10B981 : 0xFFEF4444);
            invalidate();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (animator == null) {
            animator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
            animator.setDuration(6000);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> {
                phase = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (animator == null) return;
        if (visibility == VISIBLE) {
            if (animator.isPaused()) animator.resume();
        } else {
            if (animator.isRunning() && !animator.isPaused()) animator.pause();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        int grid = 12; // 6x6 mirrored into 4 quadrants
        float size = Math.min(w, h) * 0.88f;
        float cell = size / grid;
        float gap = Math.max(1f, cell * 0.2f);
        float pxSize = cell - gap;
        float ox = (w - size) * 0.5f;
        float oy = (h - size) * 0.5f;

        float threshold = 0.25f + 0.55f * (batteryPct / 100f);

        for (int y = 0; y < 6; y++) {
            for (int x = 0; x < 6; x++) {
                float dx = 5.5f - x;
                float dy = 5.5f - y;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float wave = (float) (0.5 + 0.5 * Math.sin(dist * 1.15f - phase + (x * y) * 0.12f));

                // Symmetric mandala mask: draw only active ring pixels (pure #000000 outside)
                boolean inRing = dist >= 1.2f && dist <= 5.8f;
                if (!inRing) continue;
                boolean on = wave > (1f - threshold);
                if (!on) continue;

                Paint p = (dist < 2.2f) ? accentPaint : pixelPaint;

                // Mirror to all 4 quadrants
                drawCell(canvas, ox, oy, cell, pxSize, x, y, p);
                drawCell(canvas, ox, oy, cell, pxSize, grid - 1 - x, y, p);
                drawCell(canvas, ox, oy, cell, pxSize, x, grid - 1 - y, p);
                drawCell(canvas, ox, oy, cell, pxSize, grid - 1 - x, grid - 1 - y, p);
            }
        }
    }

    private void drawCell(Canvas c, float ox, float oy, float cell, float px, int gx, int gy, Paint p) {
        float left = ox + gx * cell;
        float top = oy + gy * cell;
        c.drawRect(left, top, left + px, top + px, p);
    }
}
