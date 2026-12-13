/*!
 *  ◈ QuiNC — Nguyễn Cao Quí
 *  Role: Software Engineer & Creative Developer
 *  URL: https://qisngx.id.vn | Copyright © 2026 QuiNC
 */
package vn.id.qisngx.clock;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Lightweight persistence for active clock mode, night dim state,
 * and optional 80% charging alert threshold.
 */
public class ClockPrefs {
    private static final String PREFS_NAME = "qix_clock_prefs";
    private static final String KEY_MODE = "clock_mode";
    private static final String KEY_DIMMED = "is_dimmed";
    private static final String KEY_CHARGE_ALERT = "charge_alert_80";

    private final SharedPreferences prefs;

    public ClockPrefs(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public int getMode() {
        int m = prefs.getInt(KEY_MODE, 0);
        return (m >= 0 && m <= 2) ? m : 0;
    }

    public void setMode(int mode) {
        prefs.edit().putInt(KEY_MODE, Math.max(0, Math.min(2, mode))).apply();
    }

    public boolean isDimmed() {
        return prefs.getBoolean(KEY_DIMMED, false);
    }

    public void setDimmed(boolean dimmed) {
        prefs.edit().putBoolean(KEY_DIMMED, dimmed).apply();
    }

    public boolean isChargeAlertEnabled() {
        return prefs.getBoolean(KEY_CHARGE_ALERT, true);
    }

    public boolean toggleChargeAlert() {
        boolean next = !isChargeAlertEnabled();
        prefs.edit().putBoolean(KEY_CHARGE_ALERT, next).apply();
        return next;
    }
}
