package vn.id.qisngx.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

public class MiniOrbitView extends View {
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dashPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF outerRect = new RectF();
    private final RectF innerRect = new RectF();

    private int batteryPct = 100;
    private boolean isCharging = false;
    private float phase = 0f;
    private ValueAnimator animator;

    public MiniOrbitView(Context context) {
        super(context);
        init(context);
    }

    public MiniOrbitView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        float d = context.getResources().getDisplayMetrics().density;
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(2f * d);
        trackPaint.setColor(0xFF18181B);

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeWidth(2.4f * d);
        arcPaint.setStrokeCap(Paint.Cap.ROUND);
        arcPaint.setColor(0xFFEF4444);

        dashPaint.setStyle(Paint.Style.STROKE);
        dashPaint.setStrokeWidth(1.2f * d);
        dashPaint.setColor(0xFF3F3F46);
        dashPaint.setPathEffect(new DashPathEffect(new float[]{4f * d, 5f * d}, 0));

        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(0xFFF87171);
    }

    public void setBatteryPct(int pct) {
        this.batteryPct = Math.max(0, Math.min(100, pct));
        invalidate();
    }

    public void setCharging(boolean charging) {
        if (this.isCharging != charging) {
            this.isCharging = charging;
            arcPaint.setColor(charging ? 0xFF10B981 : 0xFFEF4444);
            dotPaint.setColor(charging ? 0xFF34D399 : 0xFFF87171);
            invalidate();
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
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (animator == null) {
            animator = ValueAnimator.ofFloat(0f, 360f);
            animator.setDuration(20000);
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
        float cx = getWidth() * 0.5f;
        float cy = getHeight() * 0.5f;
        float r = Math.min(cx, cy) * 0.82f;
        float rIn = r * 0.65f;
        float d = getResources().getDisplayMetrics().density;

        outerRect.set(cx - r, cy - r, cx + r, cy + r);
        innerRect.set(cx - rIn, cy - rIn, cx + rIn, cy + rIn);

        canvas.drawOval(outerRect, trackPaint);
        canvas.drawArc(outerRect, -90f, (batteryPct / 100f) * 360f, false, arcPaint);

        canvas.save();
        canvas.rotate(phase, cx, cy);
        canvas.drawOval(innerRect, dashPaint);
        canvas.restore();

        double rad = Math.toRadians(((System.currentTimeMillis() % 60000L) / 60000f) * 360f - 90f);
        canvas.drawCircle(cx + (float) (rIn * Math.cos(rad)), cy + (float) (rIn * Math.sin(rad)), 2.5f * d, dotPaint);
    }
}
