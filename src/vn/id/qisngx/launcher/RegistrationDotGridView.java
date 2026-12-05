package vn.id.qisngx.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

public class RegistrationDotGridView extends View {
    private final Paint dotPaint = new Paint();

    public RegistrationDotGridView(Context context) {
        super(context);
        init();
    }

    public RegistrationDotGridView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(0xFF27272A);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        float step = 40f * d;
        float size = 1.6f * d;
        float half = size * 0.5f;

        float startX = (w % step) * 0.5f;
        float startY = (h % step) * 0.5f;

        for (float y = startY; y < h; y += step) {
            for (float x = startX; x < w; x += step) {
                canvas.drawRect(x - half, y - half, x + half, y + half, dotPaint);
            }
        }
    }
}
