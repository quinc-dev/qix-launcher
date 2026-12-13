/*!
 *  ◈ QuiNC — Nguyễn Cao Quí
 *  Role: Software Engineer & Creative Developer
 *  URL: https://qisngx.id.vn | Copyright © 2026 QuiNC
 */
package vn.id.qisngx.focus;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

public class MainActivity extends Activity {
    private FocusMatrixView focusView;
    private TextView phaseLabel;
    private TextView soundBtn;
    private TextView toggleBtn;
    private TextView resetBtn;
    private TextView preset15;
    private TextView preset25;
    private TextView preset50;
    private View contentWrap;

    private final RainSynthEngine rainSynth = new RainSynthEngine();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private int focusMins = 25;
    private int breakMins = 5;
    private boolean isBreak = false;
    private boolean isRunning = false;
    private boolean isDimmed = false;
    private long totalMs = 25 * 60 * 1000L;
    private long remainingMs = 25 * 60 * 1000L;
    private long lastTickMs = 0L;

    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isRunning) return;
            long now = System.currentTimeMillis();
            long elapsed = Math.max(0L, now - lastTickMs);
            lastTickMs = now;
            remainingMs -= elapsed;

            if (remainingMs <= 0L) {
                isBreak = !isBreak;
                totalMs = (isBreak ? breakMins : focusMins) * 60L * 1000L;
                remainingMs = totalMs;
                focusView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                Toast.makeText(MainActivity.this,
                        isBreak ? "Focus complete — take a break" : "Break over — back to focus",
                        Toast.LENGTH_SHORT).show();
                updateLabels();
            }
            focusView.updateState(remainingMs, totalMs, isBreak, isRunning);
            handler.postDelayed(this, 250L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_focus);

        contentWrap = findViewById(R.id.contentWrap);
        focusView = findViewById(R.id.focusView);
        phaseLabel = findViewById(R.id.phaseLabel);
        soundBtn = findViewById(R.id.soundBtn);
        toggleBtn = findViewById(R.id.toggleBtn);
        resetBtn = findViewById(R.id.resetBtn);
        preset15 = findViewById(R.id.preset15);
        preset25 = findViewById(R.id.preset25);
        preset50 = findViewById(R.id.preset50);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            float d = getResources().getDisplayMetrics().density;
            int padH = (int) (24 * d);
            int baseV = (int) (18 * d);
            contentWrap.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                v.setPadding(padH, bars.top + baseV, padH, bars.bottom + baseV);
                return insets;
            });
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController ctrl = getWindow().getInsetsController();
            if (ctrl != null) {
                ctrl.hide(WindowInsets.Type.systemBars());
                ctrl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        }

        toggleBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            toggleRunning();
        });
        resetBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            resetTimer();
        });
        soundBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            int next = (rainSynth.getMode() + 1) % 3;
            rainSynth.setMode(next);
            updateSoundBtn(next);
        });
        focusView.setOnClickListener(v -> toggleDim());

        preset15.setOnClickListener(v -> applyPreset(15, 3));
        preset25.setOnClickListener(v -> applyPreset(25, 5));
        preset50.setOnClickListener(v -> applyPreset(50, 10));

        updateLabels();
        focusView.updateState(remainingMs, totalMs, isBreak, isRunning);
    }

    private void toggleRunning() {
        isRunning = !isRunning;
        if (isRunning) {
            lastTickMs = System.currentTimeMillis();
            handler.post(tickRunnable);
        } else {
            handler.removeCallbacks(tickRunnable);
        }
        updateLabels();
        focusView.updateState(remainingMs, totalMs, isBreak, isRunning);
    }

    private void resetTimer() {
        isRunning = false;
        handler.removeCallbacks(tickRunnable);
        isBreak = false;
        totalMs = focusMins * 60L * 1000L;
        remainingMs = totalMs;
        updateLabels();
        focusView.updateState(remainingMs, totalMs, isBreak, isRunning);
    }

    private void applyPreset(int focus, int brk) {
        focusMins = focus;
        breakMins = brk;
        preset15.setBackgroundResource(focus == 15 ? R.drawable.bg_btn_active : R.drawable.bg_btn);
        preset15.setTextColor(focus == 15 ? 0xFFFCA5A5 : 0xFFA1A1AA);
        preset25.setBackgroundResource(focus == 25 ? R.drawable.bg_btn_active : R.drawable.bg_btn);
        preset25.setTextColor(focus == 25 ? 0xFFFCA5A5 : 0xFFA1A1AA);
        preset50.setBackgroundResource(focus == 50 ? R.drawable.bg_btn_active : R.drawable.bg_btn);
        preset50.setTextColor(focus == 50 ? 0xFFFCA5A5 : 0xFFA1A1AA);
        resetTimer();
    }

    private void updateSoundBtn(int mode) {
        if (mode == RainSynthEngine.MODE_OFF) {
            soundBtn.setText("SOUND: OFF");
            soundBtn.setTextColor(0xFFA1A1AA);
            soundBtn.setBackgroundResource(R.drawable.bg_btn);
        } else if (mode == RainSynthEngine.MODE_RAIN) {
            soundBtn.setText("SOUND: RAIN");
            soundBtn.setTextColor(0xFF6EE7B7);
            soundBtn.setBackgroundResource(R.drawable.bg_btn_active);
        } else {
            soundBtn.setText("SOUND: BROWN");
            soundBtn.setTextColor(0xFFFCA5A5);
            soundBtn.setBackgroundResource(R.drawable.bg_btn_active);
        }
    }

    private void updateLabels() {
        String label = isBreak ? "BREAK" : "FOCUS";
        phaseLabel.setText(String.format(Locale.US, "%s  ·  %02d/%02d", label, focusMins, breakMins));
        toggleBtn.setText(isRunning ? "PAUSE" : "START");
    }

    private void toggleDim() {
        isDimmed = !isDimmed;
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = isDimmed ? 0.12f : -1f;
        getWindow().setAttributes(lp);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(tickRunnable);
        rainSynth.stop();
    }
}
