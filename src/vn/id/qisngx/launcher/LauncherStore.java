/*!
 *  ◈ QuiNC — Nguyễn Cao Quí
 *  Role: Software Engineer & Creative Developer
 *  URL: https://qisngx.id.vn | Copyright © 2026 QuiNC
 */
package vn.id.qisngx.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Single persistence owner for groups, hidden packages, view mode, and launch frecency.
 * Fails closed on JSONException so corrupted payloads never silently wipe user data.
 */
public class LauncherStore {
    private static final String PREFS_NAME = "qix_launcher_prefs";
    private static final String KEY_GROUPS_JSON = "app_groups_json";
    private static final String KEY_HIDDEN_JSON = "hidden_pkgs_json";
    private static final String KEY_LOCKED_JSON = "locked_pkgs_json";
    private static final String KEY_USAGE_JSON = "app_usage_json";
    private static final String KEY_COMPACT_GRID = "compact_grid";
    private static final double MS_PER_DAY = 86_400_000.0;

    private final Context context;
    private final SharedPreferences prefs;
    private final Map<String, List<String>> groups = new LinkedHashMap<>();
    private final Set<String> hiddenPackages = new LinkedHashSet<>();
    private final Set<String> lockedPackages = new LinkedHashSet<>();
    private final Map<String, UsageEntry> usage = new HashMap<>();

    private boolean groupsReadError = false;
    private boolean hiddenReadError = false;
    private boolean lockedReadError = false;
    private boolean usageReadError = false;

    public LauncherStore(Context context) {
        this.context = context.getApplicationContext();
        this.prefs = this.context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        loadAll();
    }

    public boolean isCompactGrid() {
        return prefs.getBoolean(KEY_COMPACT_GRID, false);
    }

    public void setCompactGrid(boolean compact) {
        prefs.edit().putBoolean(KEY_COMPACT_GRID, compact).apply();
    }

    public Map<String, List<String>> getGroups() {
        return groups;
    }

    public Set<String> getHiddenPackages() {
        return hiddenPackages;
    }

    public boolean isHidden(String pkg) {
        return hiddenPackages.contains(pkg);
    }

    public boolean toggleHidden(String pkg) {
        boolean nowHidden;
        if (hiddenPackages.contains(pkg)) {
            hiddenPackages.remove(pkg);
            nowHidden = false;
        } else {
            hiddenPackages.add(pkg);
            nowHidden = true;
        }
        saveHidden();
        return nowHidden;
    }

    public boolean isLocked(String pkg) {
        return lockedPackages.contains(pkg);
    }

    public boolean toggleLocked(String pkg) {
        boolean nowLocked;
        if (lockedPackages.contains(pkg)) {
            lockedPackages.remove(pkg);
            nowLocked = false;
        } else {
            lockedPackages.add(pkg);
            nowLocked = true;
        }
        saveLocked();
        return nowLocked;
    }

    public void ensureDefaultGroups(Map<String, AppItem> appMap) {
        if (!groups.isEmpty() || groupsReadError) return;

        List<String> pinned = pickExisting(appMap, new String[]{
                "com.facebook.katana",
                "com.ss.android.ugc.trill",
                "com.facebook.orca",
                "vn.id.qisngx.clock",
                "app.screenclock",
                "com.flipqlo.screensaver"
        });
        List<String> social = pickExisting(appMap, new String[]{
                "com.facebook.katana",
                "com.ss.android.ugc.trill",
                "com.facebook.orca",
                "com.instagram.lite"
        });
        List<String> tools = pickExisting(appMap, new String[]{
                "com.openai.chatgpt",
                "com.cloudflare.onedotonedotonedotone",
                "vn.id.qisngx.clock",
                "app.screenclock",
                "com.android.settings"
        });

        groups.put("Pinned", pinned);
        groups.put("Social", social);
        groups.put("Tools", tools);
        saveGroups();
    }

    private List<String> pickExisting(Map<String, AppItem> appMap, String[] candidates) {
        List<String> result = new ArrayList<>();
        for (String c : candidates) {
            if (appMap.containsKey(c) && !result.contains(c)) {
                result.add(c);
            }
        }
        return result;
    }

    public void recordLaunch(String pkg) {
        if (pkg == null || pkg.isEmpty()) return;
        UsageEntry entry = usage.get(pkg);
        long now = System.currentTimeMillis();
        if (entry == null) {
            usage.put(pkg, new UsageEntry(1, now));
        } else {
            entry.count += 1;
            entry.lastMs = now;
        }
        saveUsage();
    }

    public double getFrecencyScore(String pkg) {
        UsageEntry entry = usage.get(pkg);
        if (entry == null || entry.count <= 0) return 0.0;
        double daysAgo = Math.max(0.0, (System.currentTimeMillis() - entry.lastMs) / MS_PER_DAY);
        return entry.count / (1.0 + (daysAgo / 7.0));
    }

    public int getLaunchCount(String pkg) {
        UsageEntry entry = usage.get(pkg);
        return entry == null ? 0 : entry.count;
    }

    public void sortByFrecency(List<AppItem> items) {
        if (items.size() <= 1) return;
        Collections.sort(items, (a, b) -> {
            double sb = getFrecencyScore(b.packageName);
            double sa = getFrecencyScore(a.packageName);
            int cmp = Double.compare(sb, sa);
            if (cmp != 0) return cmp;
            return a.label.compareToIgnoreCase(b.label);
        });
    }

    public void saveGroups() {
        if (groupsReadError) return;
        JSONObject obj = new JSONObject();
        try {
            for (Map.Entry<String, List<String>> e : groups.entrySet()) {
                JSONArray arr = new JSONArray();
                for (String pkg : e.getValue()) arr.put(pkg);
                obj.put(e.getKey(), arr);
            }
            prefs.edit().putString(KEY_GROUPS_JSON, obj.toString()).apply();
        } catch (JSONException e) {
            Toast.makeText(context, "Could not save groups", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveHidden() {
        if (hiddenReadError) return;
        JSONArray arr = new JSONArray();
        for (String pkg : hiddenPackages) arr.put(pkg);
        prefs.edit().putString(KEY_HIDDEN_JSON, arr.toString()).apply();
    }

    private void saveLocked() {
        if (lockedReadError) return;
        JSONArray arr = new JSONArray();
        for (String pkg : lockedPackages) arr.put(pkg);
        prefs.edit().putString(KEY_LOCKED_JSON, arr.toString()).apply();
    }

    private void saveUsage() {
        if (usageReadError) return;
        JSONObject obj = new JSONObject();
        try {
            for (Map.Entry<String, UsageEntry> e : usage.entrySet()) {
                JSONObject item = new JSONObject();
                item.put("c", e.getValue().count);
                item.put("t", e.getValue().lastMs);
                obj.put(e.getKey(), item);
            }
            prefs.edit().putString(KEY_USAGE_JSON, obj.toString()).apply();
        } catch (JSONException ignored) {
        }
    }

    private void loadAll() {
        loadGroups();
        loadHidden();
        loadLocked();
        loadUsage();
    }

    private void loadGroups() {
        groups.clear();
        String raw = prefs.getString(KEY_GROUPS_JSON, "");
        if (raw.isEmpty()) return;
        try {
            JSONObject obj = new JSONObject(raw);
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String name = keys.next();
                JSONArray arr = obj.optJSONArray(name);
                List<String> list = new ArrayList<>();
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        String pkg = arr.optString(i, "");
                        if (!pkg.isEmpty() && !list.contains(pkg)) list.add(pkg);
                    }
                }
                groups.put(name, list);
            }
        } catch (JSONException e) {
            groupsReadError = true;
            Toast.makeText(context, "Saved groups could not be parsed", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadHidden() {
        hiddenPackages.clear();
        String raw = prefs.getString(KEY_HIDDEN_JSON, "");
        if (raw.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String pkg = arr.optString(i, "");
                if (!pkg.isEmpty()) hiddenPackages.add(pkg);
            }
        } catch (JSONException e) {
            hiddenReadError = true;
        }
    }

    private void loadLocked() {
        lockedPackages.clear();
        String raw = prefs.getString(KEY_LOCKED_JSON, "");
        if (raw.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                String pkg = arr.optString(i, "");
                if (!pkg.isEmpty()) lockedPackages.add(pkg);
            }
        } catch (JSONException e) {
            lockedReadError = true;
        }
    }

    private void loadUsage() {
        usage.clear();
        String raw = prefs.getString(KEY_USAGE_JSON, "");
        if (raw.isEmpty()) return;
        try {
            JSONObject obj = new JSONObject(raw);
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String pkg = keys.next();
                JSONObject item = obj.optJSONObject(pkg);
                if (item != null) {
                    usage.put(pkg, new UsageEntry(item.optInt("c", 0), item.optLong("t", 0L)));
                }
            }
        } catch (JSONException e) {
            usageReadError = true;
        }
    }

    private static class UsageEntry {
        int count;
        long lastMs;

        UsageEntry(int count, long lastMs) {
            this.count = count;
            this.lastMs = lastMs;
        }
    }
}
