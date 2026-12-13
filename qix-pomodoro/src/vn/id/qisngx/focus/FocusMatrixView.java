/*!
 *  ◈ QuiNC — Nguyễn Cao Quí
 *  Role: Software Engineer & Creative Developer
 *  URL: https://qisngx.id.vn | Copyright © 2026 QuiNC
 */
package vn.id.qisngx.focus;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import java.util.Locale;

/**
 * Square-Matrix countdown renderer with 16 discrete progress blocks.
 */
public class FocusMatrixView extends View {
    private static final int BLOCK_COUNT = 16;

    private final Paint timePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint blockOnPaint = new Paint();
    private final Paint blockOffPaint = new Paint();
    private final Paint rulePaint = new Paint();

    private long remainingMs = 25 * 60 * 1000L;
    private long totalMs = 25 * 60 * 1000L;
    private boolean isBreak = false;
    private boolean isRunning = false;

    public FocusMatrixView(Context context) {
        super(context);
        init();
    }

    public FocusMatrixView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        timePaint.setColor(0xFFF4F4F5);
        timePaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        timePaint.setTextAlign(Paint.Align.CENTER);
        timePaint.setFontFeatureSettings("tnum");

        subPaint.setColor(0xFF71717A);
        subPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));
        subPaint.setTextAlign(Paint.Align.CENTER);
        subPaint.setLetterSpacing(0.14f);

        blockOnPaint.setColor(0xFFEF4444);
        blockOffPaint.setColor(0xFF1F1F24);
        rulePaint.setColor(0xFF1F1F24);
    }

    public void updateState(long remainingMs, long totalMs, boolean isBreak, boolean isRunning) {
        this.remainingMs = Math.max(0L, remainingMs);
        this.totalMs = Math.max(1L, totalMs);
        this.isBreak = isBreak;
        this.isRunning = isRunning;
        blockOnPaint.setColor(isBreak ? 0xFF10B981 : 0xFFEF4444);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        float cx = w * 0.5f;
        float cy = h * 0.48f;

        long totalSec = (remainingMs + 999L) / 1000L;
        long mins = totalSec / 60L;
        long secs = totalSec % 60L;
        String timeStr = String.format(Locale.US, "%02d:%02d", mins, secs);

        float textSize = Math.min(w * 0.23f, h * 0.26f);
        timePaint.setTextSize(textSize);
        subPaint.setTextSize(11f * d);

        float baseline = cy - (timePaint.descent() + timePaint.ascent()) * 0.5f;
        canvas.drawText(timeStr, cx, baseline, timePaint);

        String status = isRunning ? (isBreak ? "RECOVERY ACTIVE" : "DEEP FOCUS") : (isBreak ? "BREAK READY" : "PAUSED");
        canvas.drawText(status, cx, baseline - textSize * 0.92f, subPaint);

        // 16 discrete Square-Matrix progress blocks
        float barWidth = Math.min(w * 0.78f, 320f * d);
        float gap = 5f * d;
        float blockW = (barWidth - gap * (BLOCK_COUNT - 1)) / BLOCK_COUNT;
        float blockH = 8f * d;
        float startX = cx - barWidth * 0.5f;
        float startY = baseline + 34f * d;

        float progress = 1f - (remainingMs / (float) totalMs);
        int lit = Math.max(0, Math.min(BLOCK_COUNT, (int) Math.ceil(progress * BLOCK_COUNT)));

        for (int i = 0; i < BLOCK_COUNT; i++) {
            float x0 = startX + i * (blockW + gap);
            canvas.drawRect(x0, startY, x0 + blockW, startY + blockH, i < lit ? blockOnPaint : blockOffPaint);
        }

        // Hairline anchor rule
        canvas.drawRect(startX, startY + blockH + 16f * d, startX + barWidth, startY + blockH + 17f * d, rulePaint);
    }
}
