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
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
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
    private GestureDetector gestureDetector;

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            boolean charging = status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL;
            if (level >= 0 && scale > 0) {
                int pct = (level * 100) / scale;
                batteryPill.setText(charging ? pct + "% · CHG" : pct + "%");
                batteryPill.setTextColor(charging ? 0xFF6EE7B7 : 0xFFFCA5A5);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_clock);
        enterFullscreen();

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

        dateText.setText(new SimpleDateFormat("EEE dd MMM", Locale.US).format(new Date()).toUpperCase(Locale.US));

        modeToggleBtn.setOnClickListener(v -> toggleClockMode());

        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                toggleDim();
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 != null && e2 != null && Math.abs(e1.getX() - e2.getX()) > 100) {
                    toggleClockMode();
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
    }

    private void toggleClockMode() {
        clockMode = (clockMode + 1) % 3;
        flipClockView.setVisibility(clockMode == 0 ? View.VISIBLE : View.GONE);
        dotClockView.setVisibility(clockMode == 1 ? View.VISIBLE : View.GONE);
        mandalaClockView.setVisibility(clockMode == 2 ? View.VISIBLE : View.GONE);
        if (clockMode == 0) modeToggleBtn.setImageResource(R.drawable.ic_mode_flip);
        else if (clockMode == 1) modeToggleBtn.setImageResource(R.drawable.ic_mode_square);
        else modeToggleBtn.setImageResource(R.drawable.ic_mode_mandala);
        dotMode0.setBackgroundColor(clockMode == 0 ? 0xFFEF4444 : 0xFF27272A);
        dotMode1.setBackgroundColor(clockMode == 1 ? 0xFFEF4444 : 0xFF27272A);
        dotMode2.setBackgroundColor(clockMode == 2 ? 0xFFEF4444 : 0xFF27272A);
    }

    private void toggleDim() {
        isDimmed = !isDimmed;
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = isDimmed ? 0.12f : -1f;
        getWindow().setAttributes(lp);
        float hudAlpha = isDimmed ? 0.25f : 1f;
        topHud.animate().alpha(hudAlpha).setDuration(200).start();
        hintText.animate().alpha(isDimmed ? 0f : 1f).setDuration(200).start();
    }

    private void enterFullscreen() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        enterFullscreen();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(batteryReceiver);
        } catch (IllegalArgumentException ignored) {}
    }
}
