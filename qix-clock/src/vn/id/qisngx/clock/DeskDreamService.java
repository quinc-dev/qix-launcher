package vn.id.qisngx.clock;

import android.service.dreams.DreamService;
import android.view.View;

public class DeskDreamService extends DreamService {
    private boolean dotMode = false;

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(true);
        setFullscreen(true);
        setContentView(R.layout.activity_clock);

        View topHud = findViewById(R.id.topHud);
        View hintText = findViewById(R.id.hintText);
        View flip = findViewById(R.id.flipClockView);
        View dot = findViewById(R.id.dotClockView);
        topHud.setVisibility(View.GONE);
        hintText.setVisibility(View.GONE);

        findViewById(R.id.clockRoot).setOnClickListener(v -> {
            dotMode = !dotMode;
            flip.setVisibility(dotMode ? View.GONE : View.VISIBLE);
            dot.setVisibility(dotMode ? View.VISIBLE : View.GONE);
        });
    }
}
