/*!
 *  ◈ QuiNC — Nguyễn Cao Quí
 *  Role: Software Engineer & Creative Developer
 *  URL: https://qisngx.id.vn | Copyright © 2026 QuiNC
 */
package vn.id.qisngx.clock;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int CHARGE_ALERT_THRESHOLD = 80;
    private static final int MODE_COUNT = 3;

    private ClockPrefs prefs;
    private FlipClockView flipClockView;
    private DotMatrixClockView dotClockView;
    private MandalaClockView mandalaClockView;
    private TextView dateText;
    private ImageButton modeToggleBtn;
    private TextView batteryPill;
    private View topHud;
    private View hintText;
    private View dotMode0;
    private View dotMode1;
    private View dotMode2;

    private int clockMode = 0; // 0: FLIP, 1: SQUARE, 2: MANDALA
    private boolean isDimmed = false;
    private boolean chargeAlertFired = false;
    private int lastBatteryPct = -1;
    private boolean lastCharging = false;
    private GestureDetector gestureDetector;
    private final DecelerateInterpolator easeOut = new DecelerateInterpolator(2.0f);

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
            if (level < 0 || scale <= 0) return;

            int pct = (level * 100) / scale;
            lastBatteryPct = pct;
            lastCharging = charging;

            if (!charging || pct < CHARGE_ALERT_THRESHOLD - 2) {
                chargeAlertFired = false;
            }
            renderBattery(pct, charging);

            if (charging && pct >= CHARGE_ALERT_THRESHOLD && prefs.isChargeAlertEnabled() && !chargeAlertFired) {
                chargeAlertFired = true;
                batteryPill.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                pulseBatteryAlert();
                Toast.makeText(MainActivity.this, "Battery reached " + pct + "% — safe to unplug", Toast.LENGTH_SHORT).show();
            }
        }
    };

    private final BroadcastReceiver dateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateDateLabel();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_clock);

        prefs = new ClockPrefs(this);
        clockMode = prefs.getMode();
        isDimmed = prefs.isDimmed();

        flipClockView = findViewById(R.id.flipClockView);
        dotClockView = findViewById(R.id.dotClockView);
        mandalaClockView = findViewById(R.id.mandalaClockView);
        dateText = findViewById(R.id.dateText);
        modeToggleBtn = findViewById(R.id.modeToggleBtn);
        batteryPill = findViewById(R.id.batteryPill);
        topHud = findViewById(R.id.topHud);
        hintText = findViewById(R.id.hintText);
        dotMode0 = findViewById(R.id.dotMode0);
        dotMode1 = findViewById(R.id.dotMode1);
        dotMode2 = findViewById(R.id.dotMode2);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            float d = getResources().getDisplayMetrics().density;
            int padH = (int) (24 * d);
            int baseTop = (int) (14 * d);
            topHud.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                v.setPadding(padH, bars.top + baseTop, padH, 0);
                return insets;
            });
        }

        enterFullscreen();
        updateDateLabel();
        applyClockMode(clockMode, false);
        applyDimState(false);

        modeToggleBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            stepMode(1);
        });

        batteryPill.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            boolean enabled = prefs.toggleChargeAlert();
            chargeAlertFired = false;
            if (lastBatteryPct >= 0) renderBattery(lastBatteryPct, lastCharging);
            Toast.makeText(this, enabled ? "80% charge alert: ON" : "80% charge alert: OFF", Toast.LENGTH_SHORT).show();
        });

        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                isDimmed = !isDimmed;
                prefs.setDimmed(isDimmed);
                applyDimState(true);
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) > 90 && Math.abs(dx) > Math.abs(dy) * 1.3f) {
                    stepMode(dx < 0 ? 1 : -1);
                    return true;
                }
                return false;
            }
        });

        findViewById(R.id.clockRoot).setOnTouchListener((v, event) -> {
            gestureDetector.onTouchEvent(event);
            return true;
        });

        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        IntentFilter dateFilter = new IntentFilter();
        dateFilter.addAction(Intent.ACTION_DATE_CHANGED);
        dateFilter.addAction(Intent.ACTION_TIME_CHANGED);
        dateFilter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        dateFilter.addAction(Intent.ACTION_TIME_TICK);
        registerReceiver(dateReceiver, dateFilter);
    }

    private void renderBattery(int pct, boolean charging) {
        String alertFlag = (charging && pct >= CHARGE_ALERT_THRESHOLD && prefs.isChargeAlertEnabled())
                ? " · MAX" : (charging ? " · CHG" : "");
        batteryPill.setText(pct + "%" + alertFlag);
        if (charging) {
            batteryPill.setTextColor(0xFF6EE7B7);
        } else if (pct <= 20) {
            batteryPill.setTextColor(0xFFEF4444);
        } else {
            batteryPill.setTextColor(0xFFA1A1AA);
        }
    }

    private void pulseBatteryAlert() {
        batteryPill.animate().scaleX(1.08f).scaleY(1.08f).setDuration(140).withEndAction(() ->
                batteryPill.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(easeOut).start()
        ).start();
    }

    private void updateDateLabel() {
        dateText.setText(new SimpleDateFormat("EEE dd MMM", Locale.US).format(new Date()).toUpperCase(Locale.US));
    }

    private void stepMode(int delta) {
        int next = (clockMode + delta + MODE_COUNT) % MODE_COUNT;
        applyClockMode(next, true);
    }

    private void applyClockMode(int mode, boolean animate) {
        clockMode = mode;
        prefs.setMode(mode);

        View target = (mode == 0) ? flipClockView : (mode == 1 ? dotClockView : mandalaClockView);
        flipClockView.setVisibility(mode == 0 ? View.VISIBLE : View.GONE);
        dotClockView.setVisibility(mode == 1 ? View.VISIBLE : View.GONE);
        mandalaClockView.setVisibility(mode == 2 ? View.VISIBLE : View.GONE);

        if (animate) {
            target.setAlpha(0f);
            target.animate().alpha(1f).setDuration(160).setInterpolator(easeOut).start();
        } else {
            target.setAlpha(1f);
        }

        if (mode == 0) modeToggleBtn.setImageResource(R.drawable.ic_mode_flip);
        else if (mode == 1) modeToggleBtn.setImageResource(R.drawable.ic_mode_square);
        else modeToggleBtn.setImageResource(R.drawable.ic_mode_mandala);

        dotMode0.setBackgroundColor(mode == 0 ? 0xFFEF4444 : 0xFF27272A);
        dotMode1.setBackgroundColor(mode == 1 ? 0xFFEF4444 : 0xFF27272A);
        dotMode2.setBackgroundColor(mode == 2 ? 0xFFEF4444 : 0xFF27272A);
    }

    private void applyDimState(boolean animate) {
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = isDimmed ? 0.12f : -1f;
        getWindow().setAttributes(lp);
        float hudAlpha = isDimmed ? 0.25f : 1f;
        float hintAlpha = isDimmed ? 0f : 1f;
        if (animate) {
            topHud.animate().alpha(hudAlpha).setDuration(200).start();
            hintText.animate().alpha(hintAlpha).setDuration(200).start();
        } else {
            topHud.setAlpha(hudAlpha);
            hintText.setAlpha(hintAlpha);
        }
    }

    @SuppressWarnings("deprecation")
    private void enterFullscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            );
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        enterFullscreen();
        updateDateLabel();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(batteryReceiver);
            unregisterReceiver(dateReceiver);
        } catch (IllegalArgumentException ignored) {}
    }
}
