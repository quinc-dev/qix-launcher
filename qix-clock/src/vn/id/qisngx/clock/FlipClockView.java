package vn.id.qisngx.clock;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Camera;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.Calendar;
import java.util.Locale;

public class FlipClockView extends View {
    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hingePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint secTrackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint secBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF leftCard = new RectF();
    private final RectF rightCard = new RectF();
    private final Camera camera = new Camera();
    private final Matrix matrix = new Matrix();

    private String curHour = "00";
    private String prevHour = "00";
    private String curMin = "00";
    private String prevMin = "00";
    private float hourFlip = 1f;
    private float minFlip = 1f;
    private ValueAnimator hourAnim;
    private ValueAnimator minAnim;

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            updateTime(true);
            postDelayed(this, 250);
        }
    };

    public FlipClockView(Context context) {
        super(context);
        init(context);
    }

    public FlipClockView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        float d = context.getResources().getDisplayMetrics().density;

        cardPaint.setStyle(Paint.Style.FILL);
        cardPaint.setColor(0xFF0A0A0D);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1f * d);
        borderPaint.setColor(0xFF27272A);

        hingePaint.setColor(0xFF000000);
        hingePaint.setStrokeWidth(2.5f * d);

        textPaint.setColor(0xFFF4F4F5);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        textPaint.setFontFeatureSettings("tnum");

        shadePaint.setStyle(Paint.Style.FILL);

        secTrackPaint.setColor(0xFF18181B);
        secTrackPaint.setStyle(Paint.Style.FILL);

        secBarPaint.setColor(0xFFEF4444);
        secBarPaint.setStyle(Paint.Style.FILL);

        updateTime(false);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getVisibility() == VISIBLE && getWindowVisibility() == VISIBLE) {
            updateTime(false);
            post(tickRunnable);
        }
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        removeCallbacks(tickRunnable);
        if (visibility == VISIBLE && getWindowVisibility() == VISIBLE && isAttachedToWindow()) {
            updateTime(false);
            post(tickRunnable);
        }
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        removeCallbacks(tickRunnable);
        if (visibility == VISIBLE && getVisibility() == VISIBLE && isAttachedToWindow()) {
            updateTime(false);
            post(tickRunnable);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(tickRunnable);
        if (hourAnim != null) hourAnim.cancel();
        if (minAnim != null) minAnim.cancel();
        super.onDetachedFromWindow();
    }

    private void updateTime(boolean animate) {
        Calendar cal = Calendar.getInstance();
        String h = String.format(Locale.US, "%02d", cal.get(Calendar.HOUR_OF_DAY));
        String m = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE));

        if (!h.equals(curHour)) {
            prevHour = curHour;
            curHour = h;
            if (animate) startHourFlip();
            else hourFlip = 1f;
        }
        if (!m.equals(curMin)) {
            prevMin = curMin;
            curMin = m;
            if (animate) startMinFlip();
            else minFlip = 1f;
        }
        setContentDescription("Time " + curHour + ":" + curMin);
        invalidate();
    }

    private void startHourFlip() {
        if (hourAnim != null) hourAnim.cancel();
        hourAnim = ValueAnimator.ofFloat(0f, 1f);
        hourAnim.setDuration(420);
        hourAnim.setInterpolator(new DecelerateInterpolator(2.0f));
        hourAnim.addUpdateListener(a -> {
            hourFlip = (float) a.getAnimatedValue();
            invalidate();
        });
        hourAnim.start();
    }

    private void startMinFlip() {
        if (minAnim != null) minAnim.cancel();
        minAnim = ValueAnimator.ofFloat(0f, 1f);
        minAnim.setDuration(420);
        minAnim.setInterpolator(new DecelerateInterpolator(2.0f));
        minAnim.addUpdateListener(a -> {
            minFlip = (float) a.getAnimatedValue();
            invalidate();
        });
        minAnim.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        boolean landscape = w > h;

        // Subtle anti-burn-in shift every minute
        int minInt = Integer.parseInt(curMin);
        float shiftX = ((minInt % 5) - 2) * 1.2f * d;
        float shiftY = (((minInt / 5) % 3) - 1) * 1.2f * d;

        float cardW;
        float cardH;
        float gap = 16f * d;
        if (landscape) {
            cardH = Math.min(h * 0.62f, 240f * d);
            cardW = Math.min((w - gap * 3f) * 0.44f, cardH * 1.05f);
        } else {
            cardW = Math.min((w - gap * 3f) * 0.46f, 165f * d);
            cardH = cardW * 1.15f;
        }

        float totalW = cardW * 2f + gap;
        float startX = (w - totalW) * 0.5f + shiftX;
        float startY = (h - cardH) * 0.46f + shiftY;
        float radius = 4f * d;

        leftCard.set(startX, startY, startX + cardW, startY + cardH);
        rightCard.set(startX + cardW + gap, startY, startX + cardW * 2f + gap, startY + cardH);

        textPaint.setTextSize(cardH * 0.58f);

        drawFlipCard(canvas, leftCard, prevHour, curHour, hourFlip, radius);
        drawFlipCard(canvas, rightCard, prevMin, curMin, minFlip, radius);

        // Smooth seconds progress bar below cards
        Calendar cal = Calendar.getInstance();
        float secFrac = (cal.get(Calendar.SECOND) + cal.get(Calendar.MILLISECOND) / 1000f) / 60f;
        float barY = startY + cardH + 18f * d;
        float barH = 3f * d;
        canvas.drawRoundRect(startX, barY, startX + totalW, barY + barH, barH, barH, secTrackPaint);
        canvas.drawRoundRect(startX, barY, startX + totalW * secFrac, barY + barH, barH, barH, secBarPaint);
    }

    private void drawFlipCard(Canvas canvas, RectF rect, String prev, String cur, float progress, float radius) {
        float cx = rect.centerX();
        float cy = rect.centerY();
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textY = cy - (fm.ascent + fm.descent) * 0.5f;

        // Top static half (current value)
        canvas.save();
        canvas.clipRect(rect.left, rect.top, rect.right, cy);
        canvas.drawRoundRect(rect, radius, radius, cardPaint);
        canvas.drawText(cur, cx, textY, textPaint);
        canvas.restore();

        // Bottom static half (previous value during first half, current after)
        canvas.save();
        canvas.clipRect(rect.left, cy, rect.right, rect.bottom);
        canvas.drawRoundRect(rect, radius, radius, cardPaint);
        canvas.drawText(progress >= 1f ? cur : prev, cx, textY, textPaint);
        canvas.restore();

        // 3D Flip flap
        if (progress < 1f) {
            canvas.save();
            camera.save();
            if (progress < 0.5f) {
                float deg = -180f * progress; // 0 -> -90
                camera.rotateX(deg);
                camera.getMatrix(matrix);
                matrix.preTranslate(-cx, -cy);
                matrix.postTranslate(cx, cy);
                canvas.concat(matrix);
                canvas.clipRect(rect.left, rect.top, rect.right, cy);
                canvas.drawRoundRect(rect, radius, radius, cardPaint);
                canvas.drawText(prev, cx, textY, textPaint);
                shadePaint.setColor(((int) (progress * 180)) << 24);
                canvas.drawRect(rect.left, rect.top, rect.right, cy, shadePaint);
            } else {
                float deg = 180f * (1f - progress); // 90 -> 0
                camera.rotateX(deg);
                camera.getMatrix(matrix);
                matrix.preTranslate(-cx, -cy);
                matrix.postTranslate(cx, cy);
                canvas.concat(matrix);
                canvas.clipRect(rect.left, cy, rect.right, rect.bottom);
                canvas.drawRoundRect(rect, radius, radius, cardPaint);
                canvas.drawText(cur, cx, textY, textPaint);
                shadePaint.setColor(((int) ((1f - progress) * 180)) << 24);
                canvas.drawRect(rect.left, cy, rect.right, rect.bottom, shadePaint);
            }
            camera.restore();
            canvas.restore();
        }

        canvas.drawRoundRect(rect, radius, radius, borderPaint);
        canvas.drawLine(rect.left + 4f, cy, rect.right - 4f, cy, hingePaint);
    }
}
