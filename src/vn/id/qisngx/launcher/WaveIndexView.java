package vn.id.qisngx.launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.ArrayList;
import java.util.List;

public class WaveIndexView extends View {
    public interface OnLetterListener {
        void onLetterSelected(String letter, boolean isTouching);
    }

    private final List<String> letters = new ArrayList<>();
    private final Paint letterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeLetterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint waveLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubbleStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubbleTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path wavePath = new Path();
    private final RectF bubbleRect = new RectF();

    private float touchY = -1f;
    private float waveStrength = 0f; // 0..1 animated
    private int activeIndex = -1;
    private ValueAnimator strengthAnim;
    private OnLetterListener listener;

    public WaveIndexView(Context context) {
        super(context);
        init(context);
    }

    public WaveIndexView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        float d = context.getResources().getDisplayMetrics().density;

        letterPaint.setColor(0xFF71717A);
        letterPaint.setTextSize(11f * d);
        letterPaint.setTextAlign(Paint.Align.CENTER);
        letterPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));

        activeLetterPaint.setColor(0xFFEF4444);
        activeLetterPaint.setTextSize(14f * d);
        activeLetterPaint.setTextAlign(Paint.Align.CENTER);
        activeLetterPaint.setTypeface(Typeface.create("sans-serif-bold", Typeface.BOLD));

        waveLinePaint.setStyle(Paint.Style.STROKE);
        waveLinePaint.setStrokeWidth(1.5f * d);
        waveLinePaint.setColor(0x88EF4444);

        bubblePaint.setStyle(Paint.Style.FILL);
        bubblePaint.setColor(0xFFEF4444);

        bubbleStrokePaint.setStyle(Paint.Style.STROKE);
        bubbleStrokePaint.setStrokeWidth(2.5f * d);
        bubbleStrokePaint.setColor(0xFF0B0B0E);

        bubbleTextPaint.setColor(0xFFFFFFFF);
        bubbleTextPaint.setTextSize(15f * d);
        bubbleTextPaint.setTextAlign(Paint.Align.CENTER);
        bubbleTextPaint.setTypeface(Typeface.create("sans-serif-bold", Typeface.BOLD));
    }

    public void setLetters(List<String> newLetters) {
        letters.clear();
        letters.addAll(newLetters);
        invalidate();
    }

    public void setOnLetterListener(OnLetterListener listener) {
        this.listener = listener;
    }

    private void animateStrength(float target) {
        if (strengthAnim != null) strengthAnim.cancel();
        strengthAnim = ValueAnimator.ofFloat(waveStrength, target);
        strengthAnim.setDuration(target > 0.5f ? 120 : 220);
        strengthAnim.setInterpolator(new DecelerateInterpolator(2.0f));
        strengthAnim.addUpdateListener(a -> {
            waveStrength = (float) a.getAnimatedValue();
            invalidate();
        });
        strengthAnim.start();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (letters.isEmpty()) return false;
        int h = getHeight();
        if (h <= 0) return false;

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                float hitStripPx = 44f * getResources().getDisplayMetrics().density;
                if (event.getX() < getWidth() - hitStripPx) {
                    return false;
                }
                touchY = Math.max(0f, Math.min(h, event.getY()));
                animateStrength(1f);
                updateSelection(true);
                return true;

            case MotionEvent.ACTION_MOVE:
                touchY = Math.max(0f, Math.min(h, event.getY()));
                updateSelection(true);
                invalidate();
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                animateStrength(0f);
                if (listener != null && activeIndex >= 0 && activeIndex < letters.size()) {
                    listener.onLetterSelected(letters.get(activeIndex), false);
                }
                activeIndex = -1;
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void updateSelection(boolean isTouching) {
        int count = letters.size();
        if (count == 0) return;
        float topPad = getPaddingTop();
        float usableH = getHeight() - topPad - getPaddingBottom();
        if (usableH <= 0) return;

        float norm = (touchY - topPad) / usableH;
        int idx = Math.max(0, Math.min(count - 1, (int) (norm * count)));
        if (idx != activeIndex) {
            activeIndex = idx;
            performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            if (listener != null) {
                listener.onLetterSelected(letters.get(idx), isTouching);
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int count = letters.size();
        if (count == 0) return;

        int w = getWidth();
        int h = getHeight();
        float d = getResources().getDisplayMetrics().density;
        float topPad = getPaddingTop();
        float usableH = h - topPad - getPaddingBottom();
        float step = usableH / count;

        float baseX = w - 16f * d;
        float maxWaveOffset = 20f * d * waveStrength;
        float sigma = 34f * d;

        // Draw subtle wave spine when active
        if (waveStrength > 0.02f && touchY >= 0f) {
            wavePath.reset();
            int samples = 36;
            for (int i = 0; i <= samples; i++) {
                float y = topPad + (usableH * i / samples);
                float dy = y - touchY;
                float gauss = (float) Math.exp(-(dy * dy) / (2f * sigma * sigma));
                float x = baseX - (maxWaveOffset * gauss);
                if (i == 0) wavePath.moveTo(x, y);
                else wavePath.lineTo(x, y);
            }
            canvas.drawPath(wavePath, waveLinePaint);
        }

        // Draw A-Z letters with Gaussian wave offset
        for (int i = 0; i < count; i++) {
            float cy = topPad + step * (i + 0.5f);
            float offset = 0f;
            if (waveStrength > 0.01f && touchY >= 0f) {
                float dy = cy - touchY;
                float gauss = (float) Math.exp(-(dy * dy) / (2f * sigma * sigma));
                offset = maxWaveOffset * gauss;
            }
            float x = baseX - offset;
            Paint p = (i == activeIndex && waveStrength > 0.2f) ? activeLetterPaint : letterPaint;
            Paint.FontMetrics fm = p.getFontMetrics();
            float textY = cy - (fm.ascent + fm.descent) * 0.5f;
            canvas.drawText(letters.get(i), x, textY, p);
        }

        // Floating square letter indicator box clear of thumb and never clipped
        if (waveStrength > 0.15f && activeIndex >= 0 && activeIndex < count) {
            float br = 15f * d * waveStrength;
            float bx = Math.max(br + 4f * d, baseX - maxWaveOffset - 26f * d);
            float by = Math.max(28f * d, Math.min(h - 28f * d, touchY));
            bubbleRect.set(bx - br, by - br, bx + br, by + br);
            canvas.drawRect(bubbleRect, bubblePaint);
            canvas.drawRect(bubbleRect, bubbleStrokePaint);
            Paint.FontMetrics bfm = bubbleTextPaint.getFontMetrics();
            canvas.drawText(letters.get(activeIndex), bx, by - (bfm.ascent + bfm.descent) * 0.5f, bubbleTextPaint);
        }
    }
}
