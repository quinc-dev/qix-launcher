package vn.id.qisngx.clock;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import java.util.Calendar;
import java.util.Locale;

public class MandalaClockView extends View {
    private final Paint pixelPaint = new Paint();
    private final Paint dimPaint = new Paint();
    private final Paint accentPaint = new Paint();
    private final Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float phase = 0f;
    private ValueAnimator animator;

    public MandalaClockView(Context context) {
        super(context);
        init(context);
    }

    public MandalaClockView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        float d = context.getResources().getDisplayMetrics().density;
        pixelPaint.setStyle(Paint.Style.FILL);
        pixelPaint.setColor(0xFFF4F4F5);

        dimPaint.setStyle(Paint.Style.FILL);
        dimPaint.setColor(0xFF141418);

        accentPaint.setStyle(Paint.Style.FILL);
        accentPaint.setColor(0xFFEF4444);

        timePaint.setColor(0xFFF4F4F5);
        timePaint.setTextSize(34f * d);
        timePaint.setTextAlign(Paint.Align.CENTER);
        timePaint.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        timePaint.setFontFeatureSettings("tnum");
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (animator == null) {
            animator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
            animator.setDuration(8000);
            animator.setRepeatCount(ValueAnimator.INFINITE);
            animator.setInterpolator(new LinearInterpolator());
            animator.addUpdateListener(a -> {
                phase = (float) a.getAnimatedValue();
                if (getVisibility() == VISIBLE && getWindowVisibility() == VISIBLE) {
                    invalidate();
                }
            });
            animator.start();
            if (getVisibility() != VISIBLE || getWindowVisibility() != VISIBLE) {
                animator.pause();
            }
        }
    }

    private void syncAnimatorState() {
        if (animator == null) return;
        if (getVisibility() == VISIBLE && getWindowVisibility() == VISIBLE && isAttachedToWindow()) {
            if (animator.isPaused()) animator.resume();
        } else {
            if (animator.isRunning() && !animator.isPaused()) animator.pause();
        }
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        syncAnimatorState();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        syncAnimatorState();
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

        float d = getResources().getDisplayMetrics().density;
        int grid = 16; // 8x8 mirrored 4-way
        float size = Math.min(w * 0.72f, h * 0.50f);
        float cell = size / grid;
        float gap = Math.max(1.5f, cell * 0.22f);
        float pxSize = cell - gap;
        float ox = (w - size) * 0.5f;
        float oy = (h - size) * 0.40f;

        Calendar cal = Calendar.getInstance();
        int sec = cal.get(Calendar.SECOND);

        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                float dx = 7.5f - x;
                float dy = 7.5f - y;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float angle = (float) Math.atan2(dy, dx);
                float wave = (float) (0.5 + 0.5 * Math.sin(dist * 0.95f - phase + Math.cos(angle * 4f) * 0.9f));

                boolean ring = dist >= 1.5f && dist <= 7.8f;
                boolean on = ring && wave > 0.45f;

                Paint p = dimPaint;
                if (on) {
                    p = (dist < 2.6f && (sec % 2 == 0)) ? accentPaint : pixelPaint;
                }

                drawCell(canvas, ox, oy, cell, pxSize, x, y, p);
                drawCell(canvas, ox, oy, cell, pxSize, grid - 1 - x, y, p);
                drawCell(canvas, ox, oy, cell, pxSize, x, grid - 1 - y, p);
                drawCell(canvas, ox, oy, cell, pxSize, grid - 1 - x, grid - 1 - y, p);
            }
        }

        String timeStr = String.format(Locale.US, "%02d:%02d:%02d",
                cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), sec);
        canvas.drawText(timeStr, w * 0.5f, oy + size + 46f * d, timePaint);
    }

    private void drawCell(Canvas c, float ox, float oy, float cell, float px, int gx, int gy, Paint p) {
        float left = ox + gx * cell;
        float top = oy + gy * cell;
        c.drawRect(left, top, left + px, top + px, p);
    }
}
