package vn.id.qisngx.clock;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.Calendar;

public class DotMatrixClockView extends View {
    // 5x7 bitmaps for digits 0..9
    private static final int[][] DIGITS = {
            {0x0E, 0x11, 0x13, 0x15, 0x19, 0x11, 0x0E}, // 0
            {0x04, 0x0C, 0x04, 0x04, 0x04, 0x04, 0x0E}, // 1
            {0x0E, 0x11, 0x01, 0x06, 0x08, 0x10, 0x1F}, // 2
            {0x1F, 0x02, 0x04, 0x06, 0x01, 0x11, 0x0E}, // 3
            {0x02, 0x06, 0x0A, 0x12, 0x1F, 0x02, 0x02}, // 4
            {0x1F, 0x10, 0x1E, 0x01, 0x01, 0x11, 0x0E}, // 5
            {0x06, 0x08, 0x10, 0x1E, 0x11, 0x11, 0x0E}, // 6
            {0x1F, 0x01, 0x02, 0x04, 0x08, 0x08, 0x08}, // 7
            {0x0E, 0x11, 0x11, 0x0E, 0x11, 0x11, 0x0E}, // 8
            {0x0E, 0x11, 0x11, 0x0F, 0x01, 0x02, 0x0C}  // 9
    };

    private final Paint activeDot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dimDot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint colonDot = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint colonDim = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            invalidate();
            postDelayed(this, 500);
        }
    };

    public DotMatrixClockView(Context context) {
        super(context);
        init();
    }

    public DotMatrixClockView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        activeDot.setColor(0xFFF4F4F5);
        dimDot.setColor(0xFF18181B);
        colonDot.setColor(0xFFEF4444);
        colonDim.setColor(0xFF271416);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getVisibility() == VISIBLE && getWindowVisibility() == VISIBLE) {
            post(tickRunnable);
        }
    }

    @Override
    protected void onVisibilityChanged(View changedView, int visibility) {
        super.onVisibilityChanged(changedView, visibility);
        removeCallbacks(tickRunnable);
        if (visibility == VISIBLE && getWindowVisibility() == VISIBLE && isAttachedToWindow()) {
            post(tickRunnable);
        }
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        removeCallbacks(tickRunnable);
        if (visibility == VISIBLE && getVisibility() == VISIBLE && isAttachedToWindow()) {
            post(tickRunnable);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(tickRunnable);
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        Calendar cal = Calendar.getInstance();
        int hr = cal.get(Calendar.HOUR_OF_DAY);
        int mn = cal.get(Calendar.MINUTE);
        int sec = cal.get(Calendar.SECOND);

        int[] d = {hr / 10, hr % 10, mn / 10, mn % 10};

        // Crisp square pixels (0dp radius)
        float pitch = Math.min(w * 0.86f / 26f, h * 0.45f / 7f);
        float half = pitch * 0.36f;
        float totalW = 25f * pitch;
        float totalH = 6f * pitch;

        float startX = (w - totalW) * 0.5f;
        float startY = (h - totalH) * 0.46f;

        float[] xOffsets = {0f, 6.2f * pitch, 14.8f * pitch, 21f * pitch};
        for (int idx = 0; idx < 4; idx++) {
            drawDigit(canvas, d[idx], startX + xOffsets[idx], startY, pitch, half);
        }

        // Blinking crimson square colon at center
        float colonX = startX + 12.5f * pitch;
        Paint cp = (sec % 2 == 0) ? colonDot : colonDim;
        float ch = half * 1.05f;
        canvas.drawRect(colonX - ch, startY + 2f * pitch - ch, colonX + ch, startY + 2f * pitch + ch, cp);
        canvas.drawRect(colonX - ch, startY + 4f * pitch - ch, colonX + ch, startY + 4f * pitch + ch, cp);
    }

    private void drawDigit(Canvas canvas, int digit, float ox, float oy, float pitch, float half) {
        int[] rows = DIGITS[digit];
        for (int row = 0; row < 7; row++) {
            int bits = rows[row];
            for (int col = 0; col < 5; col++) {
                boolean on = ((bits >> (4 - col)) & 1) == 1;
                float cx = ox + col * pitch;
                float cy = oy + row * pitch;
                canvas.drawRect(cx - half, cy - half, cx + half, cy + half, on ? activeDot : dimDot);
            }
        }
    }
}
