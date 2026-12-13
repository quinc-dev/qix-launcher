package vn.id.qisngx.focus;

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
        dotPaint.setColor(0xFF222226);
        dotPaint.setStyle(Paint.Style.FILL);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float d = getResources().getDisplayMetrics().density;
        float step = 40f * d;
        float size = 1.5f * d;
        float w = getWidth();
        float h = getHeight();
        for (float y = step * 0.5f; y < h; y += step) {
            for (float x = step * 0.5f; x < w; x += step) {
                canvas.drawRect(x, y, x + size, y + size, dotPaint);
            }
        }
    }
}
