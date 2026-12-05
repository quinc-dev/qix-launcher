/*!
 *  ◈ QuiNC — Nguyễn Cao Quí
 *  Role: Software Engineer & Creative Developer
 *  URL: https://qisngx.id.vn | Copyright © 2026 QuiNC
 */
package vn.id.qisngx.launcher;

import android.app.Activity;
import android.app.Dialog;
import android.app.role.RoleManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String PREFS_NAME = "qix_launcher_prefs";
    private static final String KEY_GROUPS_JSON = "app_groups_json";
    private static final String KEY_COMPACT_GRID = "compact_grid";
    private static final String GROUP_ALL = "All";
    private static final int REQ_HOME_ROLE = 101;

    private PixelMandalaView miniOrbit;
    private View clockTextArea;
    private ImageButton viewModeBtn;
    private TextView batteryText;
    private TextView defaultPromptBanner;
    private HorizontalScrollView groupScroll;
    private LinearLayout groupBar;
    private EditText searchInput;
    private ImageButton clearSearchBtn;
    private ListView appList;
    private GridView appGrid;
    private View emptyState;
    private TextView emptyTitle;
    private TextView emptySubtitle;
    private TextView emptyActionBtn;
    private WaveIndexView waveIndex;
    private AppAdapter appAdapter;

    private final List<AppItem> allApps = new ArrayList<>();
    private final Map<String, AppItem> appMap = new HashMap<>();
    private final Map<String, List<String>> groups = new LinkedHashMap<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final DecelerateInterpolator easeOut = new DecelerateInterpolator(2.2f);
    private GestureDetector groupSwipeDetector;

    private String activeGroup = "Pinned";
    private boolean isCompactGrid = false;
    private int touchSlop;
    private float pressStartY;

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
                batteryText.setText(charging ? pct + "% · CHG" : pct + "%");
                batteryText.setTextColor(charging ? 0xFF6EE7B7 : 0xFFA1A1AA);
                batteryText.setBackgroundResource(charging ? R.drawable.bg_pill_charging : R.drawable.bg_pill_surface);
                miniOrbit.setBatteryPct(pct);
                miniOrbit.setCharging(charging);
            }
        }
    };

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            loadInstalledApps();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        groupSwipeDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (e1 == null || e2 == null) return false;
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) > 90 && Math.abs(dx) > Math.abs(dy) * 1.4f && Math.abs(velocityX) > 250) {
                    stepGroup(dx < 0 ? 1 : -1);
                    return true;
                }
                return false;
            }
        });
        View rootContent = findViewById(R.id.rootContent);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            float d = getResources().getDisplayMetrics().density;
            int padH = (int) (20 * d);
            int padR = (int) (12 * d);
            int baseTop = (int) (12 * d);
            int baseBottom = (int) (12 * d);
            rootContent.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                int bottom = Math.max(bars.bottom, ime.bottom) + baseBottom;
                v.setPadding(padH, bars.top + baseTop, padR, bottom);
                return insets;
            });
        }
        miniOrbit = findViewById(R.id.miniOrbit);
        clockTextArea = findViewById(R.id.clockTextArea);
        viewModeBtn = findViewById(R.id.viewModeBtn);
        batteryText = findViewById(R.id.batteryText);
        defaultPromptBanner = findViewById(R.id.defaultPromptBanner);
        groupScroll = findViewById(R.id.groupScroll);
        groupBar = findViewById(R.id.groupBar);
        searchInput = findViewById(R.id.searchInput);
        clearSearchBtn = findViewById(R.id.clearSearchBtn);
        appList = findViewById(R.id.appList);
        appGrid = findViewById(R.id.appGrid);
        emptyState = findViewById(R.id.emptyState);
        emptyTitle = findViewById(R.id.emptyTitle);
        emptySubtitle = findViewById(R.id.emptySubtitle);
        emptyActionBtn = findViewById(R.id.emptyActionBtn);
        waveIndex = findViewById(R.id.waveIndex);

        isCompactGrid = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).getBoolean(KEY_COMPACT_GRID, false);

        appAdapter = new AppAdapter(this);
        appAdapter.setCompactGrid(isCompactGrid);
        appList.setAdapter(appAdapter);
        appGrid.setAdapter(appAdapter);
        syncViewModeUI();

        clockTextArea.setOnClickListener(v -> {
            try {
                startActivity(new Intent(AlarmClock.ACTION_SHOW_ALARMS));
            } catch (Exception ignored) {}
        });

        viewModeBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            isCompactGrid = !isCompactGrid;
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_COMPACT_GRID, isCompactGrid)
                    .apply();
            appAdapter.setCompactGrid(isCompactGrid);
            syncViewModeUI();
            refreshVisibleList();
        });

        defaultPromptBanner.setOnClickListener(v -> requestDefaultHome());

        miniOrbit.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(70).withEndAction(() ->
                    v.animate().scaleX(1f).scaleY(1f).setDuration(160).setInterpolator(easeOut).start()
            ).start();
            if (appMap.containsKey("vn.id.qisngx.clock")) {
                launchApp("vn.id.qisngx.clock");
            } else if (appMap.containsKey("app.screenclock")) {
                launchApp("app.screenclock");
            } else if (appMap.containsKey("com.flipqlo.screensaver")) {
                launchApp("com.flipqlo.screensaver");
            }
        });

        waveIndex.setOnLetterListener((letter, isTouching) -> {
            if (!searchInput.getText().toString().isEmpty()) {
                searchInput.setText("");
                hideKeyboard();
            }
            if (!GROUP_ALL.equals(activeGroup)) {
                activeGroup = GROUP_ALL;
                renderGroupBar();
                updateList(allApps);
            }
            int idx = appAdapter.findIndexForLetter(letter);
            if (isCompactGrid) {
                appGrid.setSelection(idx);
            } else {
                appList.setSelectionFromTop(idx, 12);
            }
        });

        wireCollectionView(appList);
        wireCollectionView(appGrid);
        emptyState.setOnTouchListener((v, e) -> {
            groupSwipeDetector.onTouchEvent(e);
            return true;
        });

        clearSearchBtn.setOnClickListener(v -> {
            searchInput.setText("");
            hideKeyboard();
        });

        emptyActionBtn.setOnClickListener(v -> {
            if (!searchInput.getText().toString().isEmpty()) {
                searchInput.setText("");
                hideKeyboard();
            } else {
                selectGroup(GROUP_ALL);
            }
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearSearchBtn.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                applyFilter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));

        IntentFilter pkgFilter = new IntentFilter();
        pkgFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        pkgFilter.addDataScheme("package");
        registerReceiver(packageReceiver, pkgFilter);

        loadGroupsPrefs();
        loadInstalledApps();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (searchInput != null && !searchInput.getText().toString().isEmpty()) {
            searchInput.setText("");
            hideKeyboard();
        }
        if (!"Pinned".equals(activeGroup) && groups.containsKey("Pinned")) {
            selectGroup("Pinned");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateDefaultPromptVisibility();
    }

    private void updateDefaultPromptVisibility() {
        boolean isDefault = false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            RoleManager rm = getSystemService(RoleManager.class);
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                isDefault = rm.isRoleHeld(RoleManager.ROLE_HOME);
            }
        } else {
            Intent homeIntent = new Intent(Intent.ACTION_MAIN);
            homeIntent.addCategory(Intent.CATEGORY_HOME);
            ResolveInfo ri = getPackageManager().resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY);
            isDefault = ri != null && ri.activityInfo != null && getPackageName().equals(ri.activityInfo.packageName);
        }
        defaultPromptBanner.setVisibility(isDefault ? View.GONE : View.VISIBLE);
    }

    private void requestDefaultHome() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            RoleManager rm = getSystemService(RoleManager.class);
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                try {
                    Intent roleIntent = rm.createRequestRoleIntent(RoleManager.ROLE_HOME);
                    startActivityForResult(roleIntent, REQ_HOME_ROLE);
                    return;
                } catch (Exception ignored) {}
            }
        }
        startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_HOME_ROLE) {
            updateDefaultPromptVisibility();
        }
    }

    private void syncViewModeUI() {
        viewModeBtn.setImageResource(isCompactGrid ? R.drawable.ic_list_rows : R.drawable.ic_grid_square);
        viewModeBtn.setBackgroundResource(isCompactGrid ? R.drawable.bg_pill_active : R.drawable.bg_pill_surface);
    }

    private void wireCollectionView(AbsListView view) {
        view.setOnItemClickListener((parent, itemView, position, id) -> {
            AppItem item = appAdapter.getItem(position);
            launchApp(item.packageName);
        });

        view.setOnItemLongClickListener((parent, itemView, position, id) -> {
            itemView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            AppItem item = appAdapter.getItem(position);
            showAppActionsSheet(item);
            return true;
        });

        view.setOnTouchListener((v, event) -> {
            groupSwipeDetector.onTouchEvent(event);
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                pressStartY = event.getY();
                int pos = view.pointToPosition((int) event.getX(), (int) event.getY());
                if (pos >= 0) {
                    View child = view.getChildAt(pos - view.getFirstVisiblePosition());
                    if (child != null) {
                        child.animate().scaleX(0.96f).scaleY(0.96f).setDuration(70).start();
                    }
                }
            } else if ((event.getActionMasked() == MotionEvent.ACTION_MOVE && Math.abs(event.getY() - pressStartY) > touchSlop)
                    || event.getActionMasked() == MotionEvent.ACTION_UP
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                for (int i = 0; i < view.getChildCount(); i++) {
                    View child = view.getChildAt(i);
                    if (child != null && child.getScaleX() < 1f) {
                        child.animate().scaleX(1f).scaleY(1f).setDuration(150).setInterpolator(easeOut).start();
                    }
                }
            }
            return false;
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(batteryReceiver);
            unregisterReceiver(packageReceiver);
        } catch (IllegalArgumentException ignored) {}
        executor.shutdownNow();
    }

    @Override
    public void onBackPressed() {
        if (!searchInput.getText().toString().isEmpty()) {
            searchInput.setText("");
            hideKeyboard();
        } else if (!"Pinned".equals(activeGroup) && groups.containsKey("Pinned")) {
            selectGroup("Pinned");
        }
    }

    private void loadInstalledApps() {
        executor.execute(() -> {
            PackageManager pm = getPackageManager();
            Intent intent = new Intent(Intent.ACTION_MAIN, null);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> resolved = pm.queryIntentActivities(intent, 0);

            List<AppItem> items = new ArrayList<>();
            Map<String, AppItem> map = new HashMap<>();
            String selfPkg = getPackageName();

            for (ResolveInfo ri : resolved) {
                String pkg = ri.activityInfo.packageName;
                if (pkg.equals(selfPkg)) continue;
                CharSequence labelSeq = ri.loadLabel(pm);
                String label = labelSeq != null ? labelSeq.toString() : pkg;
                AppItem item = new AppItem(pkg, label, ri.loadIcon(pm));
                items.add(item);
                map.put(pkg, item);
            }

            Collections.sort(items, Comparator.comparing(a -> a.label.toLowerCase(Locale.ROOT)));

            Set<String> letterSet = new LinkedHashSet<>();
            for (AppItem item : items) {
                String lbl = item.label.trim();
                if (lbl.isEmpty()) continue;
                char ch = Character.toUpperCase(lbl.charAt(0));
                letterSet.add(Character.isLetter(ch) ? String.valueOf(ch) : "#");
            }
            List<String> letters = new ArrayList<>(letterSet);

            runOnUiThread(() -> {
                allApps.clear();
                allApps.addAll(items);
                appMap.clear();
                appMap.putAll(map);
                waveIndex.setLetters(letters);
                ensureDefaultGroups();
                renderGroupBar();
                refreshVisibleList();
            });
        });
    }

    private void loadGroupsPrefs() {
        groups.clear();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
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
                        list.add(arr.optString(i));
                    }
                }
                groups.put(name, list);
            }
            if (!groups.isEmpty() && !groups.containsKey(activeGroup)) {
                activeGroup = groups.keySet().iterator().next();
            }
        } catch (JSONException e) {
            groups.clear();
            Toast.makeText(this, "Could not read saved groups", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveGroupsPrefs() {
        JSONObject obj = new JSONObject();
        try {
            for (Map.Entry<String, List<String>> e : groups.entrySet()) {
                JSONArray arr = new JSONArray();
                for (String pkg : e.getValue()) arr.put(pkg);
                obj.put(e.getKey(), arr);
            }
            getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                    .edit()
                    .putString(KEY_GROUPS_JSON, obj.toString())
                    .apply();
        } catch (JSONException e) {
            Toast.makeText(this, "Could not save groups", Toast.LENGTH_SHORT).show();
        }
    }

    private void ensureDefaultGroups() {
        if (!groups.isEmpty()) return;

        List<String> pinned = new ArrayList<>();
        String[] pinCandidates = {
                "com.facebook.katana",
                "com.ss.android.ugc.trill",
                "com.facebook.orca",
                "app.screenclock",
                "com.flipqlo.screensaver"
        };
        for (String c : pinCandidates) {
            if (appMap.containsKey(c)) pinned.add(c);
        }

        List<String> social = new ArrayList<>();
        String[] socCandidates = {
                "com.facebook.katana",
                "com.ss.android.ugc.trill",
                "com.facebook.orca",
                "com.instagram.lite"
        };
        for (String c : socCandidates) {
            if (appMap.containsKey(c)) social.add(c);
        }

        List<String> tools = new ArrayList<>();
        String[] toolCandidates = {
                "com.openai.chatgpt",
                "com.cloudflare.onedotonedotonedotone",
                "app.screenclock",
                "com.flipqlo.screensaver",
                "com.android.settings"
        };
        for (String c : toolCandidates) {
            if (appMap.containsKey(c)) tools.add(c);
        }

        groups.put("Pinned", pinned);
        groups.put("Social", social);
        groups.put("Tools", tools);
        saveGroupsPrefs();
    }

    private void renderGroupBar() {
        groupBar.removeAllViews();
        float d = getResources().getDisplayMetrics().density;

        for (String name : groups.keySet()) {
            addGroupPill(name, name.equals(activeGroup), d, true);
        }
        addGroupPill(GROUP_ALL, GROUP_ALL.equals(activeGroup), d, false);
        addAddGroupPill(d);
        groupScroll.post(() -> {
            for (int i = 0; i < groupBar.getChildCount(); i++) {
                View pill = groupBar.getChildAt(i);
                if (pill instanceof TextView && activeGroup.equals(((TextView) pill).getText().toString())) {
                    int targetX = Math.max(0, pill.getLeft() - (groupScroll.getWidth() - pill.getWidth()) / 2);
                    groupScroll.smoothScrollTo(targetX, 0);
                    break;
                }
            }
        });
    }

    private void addGroupPill(String name, boolean selected, float d, boolean editable) {
        TextView tv = new TextView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, (int) (36 * d));
        lp.setMarginEnd((int) (8 * d));
        tv.setLayoutParams(lp);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding((int) (14 * d), 0, (int) (14 * d), 0);
        tv.setText(name);
        tv.setTextSize(12f);
        tv.setTextColor(selected ? 0xFFFCA5A5 : 0xFFA1A1AA);
        tv.setBackgroundResource(selected ? R.drawable.bg_pill_active : R.drawable.bg_pill_surface);
        tv.setOnClickListener(v -> selectGroup(name));
        if (editable) {
            tv.setOnLongClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                showGroupActionsSheet(name);
                return true;
            });
        }
        groupBar.addView(tv);
    }

    private void addAddGroupPill(float d) {
        TextView tv = new TextView(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, (int) (36 * d));
        tv.setLayoutParams(lp);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding((int) (14 * d), 0, (int) (14 * d), 0);
        tv.setText("+ Group");
        tv.setTextSize(12f);
        tv.setTextColor(0xFF71717A);
        tv.setBackgroundResource(R.drawable.bg_pill_surface);
        tv.setOnClickListener(v -> showCreateGroupSheet(null));
        groupBar.addView(tv);
    }

    private void stepGroup(int delta) {
        List<String> order = new ArrayList<>(groups.keySet());
        order.add(GROUP_ALL);
        if (order.isEmpty()) return;
        int cur = order.indexOf(activeGroup);
        if (cur < 0) cur = 0;
        int next = (cur + delta + order.size()) % order.size();
        String target = order.get(next);
        groupBar.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        selectGroupWithDir(target, delta);
    }

    private void selectGroup(String name) {
        selectGroupWithDir(name, 0);
    }

    private void selectGroupWithDir(String name, int dir) {
        activeGroup = name;
        searchInput.setText("");
        hideKeyboard();
        renderGroupBar();
        View activeView = isCompactGrid ? appGrid : appList;
        activeView.setAlpha(0f);
        activeView.setTranslationX(dir == 0 ? 0f : dir * 48f);
        activeView.setTranslationY(dir == 0 ? 12f : 0f);
        refreshVisibleList();
        activeView.animate().alpha(1f).translationX(0f).translationY(0f).setDuration(170).setInterpolator(easeOut).start();
    }

    private void updateList(List<AppItem> list) {
        appAdapter.setVisibleApps(list);
        Set<String> visibleLetters = new LinkedHashSet<>();
        for (AppItem item : list) {
            String lbl = item.label.trim();
            if (lbl.isEmpty()) continue;
            char ch = Character.toUpperCase(lbl.charAt(0));
            visibleLetters.add(Character.isLetter(ch) ? String.valueOf(ch) : "#");
        }
        waveIndex.setLetters(new ArrayList<>(visibleLetters));
        if (list.isEmpty()) {
            appList.setVisibility(View.GONE);
            appGrid.setVisibility(View.GONE);
            emptyState.setVisibility(View.VISIBLE);
            String q = searchInput.getText().toString().trim();
            if (!q.isEmpty()) {
                emptyTitle.setText("No matches for \"" + q + "\"");
                emptySubtitle.setText("Try a shorter keyword or clear search.");
                emptyActionBtn.setText("Clear Search");
            } else {
                emptyTitle.setText("Empty group");
                emptySubtitle.setText("Long-press any app in All to add it here.");
                emptyActionBtn.setText("Browse All Apps");
            }
        } else {
            emptyState.setVisibility(View.GONE);
            appList.setVisibility(isCompactGrid ? View.GONE : View.VISIBLE);
            appGrid.setVisibility(isCompactGrid ? View.VISIBLE : View.GONE);
        }
    }

    private void refreshVisibleList() {
        if (GROUP_ALL.equals(activeGroup)) {
            updateList(allApps);
            return;
        }
        List<String> pkgs = groups.get(activeGroup);
        List<AppItem> list = new ArrayList<>();
        if (pkgs != null) {
            for (String p : pkgs) {
                AppItem item = appMap.get(p);
                if (item != null) list.add(item);
            }
        }
        updateList(list);
    }

    private void applyFilter(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            refreshVisibleList();
            return;
        }
        List<AppItem> filtered = new ArrayList<>();
        for (AppItem item : allApps) {
            if (item.label.toLowerCase(Locale.ROOT).contains(q)) {
                filtered.add(item);
            }
        }
        updateList(filtered);
    }

    private Dialog createBottomSheet(int layoutRes) {
        Dialog dialog = new Dialog(this, R.style.SheetDialogTheme);
        dialog.setContentView(layoutRes);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        View backdrop = dialog.findViewById(R.id.sheetBackdrop);
        View card = dialog.findViewById(R.id.sheetCard);

        backdrop.setOnClickListener(v -> dismissSheet(dialog, card));
        card.setOnClickListener(v -> {});

        card.setTranslationY(500f);
        card.setAlpha(0f);
        dialog.setOnShowListener(d -> card.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(220)
                .setInterpolator(easeOut)
                .start());
        return dialog;
    }

    private void dismissSheet(Dialog dialog, View card) {
        card.animate()
                .translationY(420f)
                .alpha(0f)
                .setDuration(160)
                .setInterpolator(easeOut)
                .withEndAction(dialog::dismiss)
                .start();
    }

    private void showAppActionsSheet(AppItem item) {
        Dialog dialog = createBottomSheet(R.layout.sheet_app_actions);
        View card = dialog.findViewById(R.id.sheetCard);

        ((ImageView) dialog.findViewById(R.id.sheetAppIcon)).setImageDrawable(item.icon);
        ((TextView) dialog.findViewById(R.id.sheetAppTitle)).setText(item.label);
        ((TextView) dialog.findViewById(R.id.sheetAppPkg)).setText(item.packageName);

        LinearLayout groupList = dialog.findViewById(R.id.sheetGroupList);
        float d = getResources().getDisplayMetrics().density;

        for (String gName : groups.keySet()) {
            List<String> pkgs = groups.get(gName);
            boolean inGroup = pkgs != null && pkgs.contains(item.packageName);

            TextView row = new TextView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, (int) (46 * d));
            lp.bottomMargin = (int) (8 * d);
            row.setLayoutParams(lp);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding((int) (16 * d), 0, (int) (16 * d), 0);
            row.setTextSize(14f);
            updateGroupToggleRow(row, gName, inGroup);

            row.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                boolean nowIn;
                if (pkgs.contains(item.packageName)) {
                    pkgs.remove(item.packageName);
                    nowIn = false;
                } else {
                    pkgs.add(item.packageName);
                    nowIn = true;
                }
                saveGroupsPrefs();
                refreshVisibleList();
                updateGroupToggleRow(row, gName, nowIn);
            });
            groupList.addView(row);
        }

        dialog.findViewById(R.id.sheetNewGroupBtn).setOnClickListener(v -> {
            dismissSheet(dialog, card);
            showCreateGroupSheet(item.packageName);
        });

        dialog.findViewById(R.id.sheetAppInfoBtn).setOnClickListener(v -> {
            dismissSheet(dialog, card);
            Intent info = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            info.setData(Uri.parse("package:" + item.packageName));
            startActivity(info);
        });

        dialog.show();
    }

    private void updateGroupToggleRow(TextView row, String groupName, boolean active) {
        row.setText(active ? groupName + "   ·   Added" : groupName);
        row.setTextColor(active ? 0xFFFCA5A5 : 0xFFE4E4E7);
        row.setBackgroundResource(active ? R.drawable.bg_pill_active : R.drawable.bg_pill_surface);
    }

    private void showGroupActionsSheet(String groupName) {
        Dialog dialog = createBottomSheet(R.layout.sheet_input);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                            | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        View card = dialog.findViewById(R.id.sheetCard);
        TextView title = dialog.findViewById(R.id.sheetInputTitle);
        EditText input = dialog.findViewById(R.id.sheetInputField);
        TextView cancelBtn = dialog.findViewById(R.id.sheetCancelBtn);
        TextView confirmBtn = dialog.findViewById(R.id.sheetConfirmBtn);

        title.setText("Manage \"" + groupName + "\"");
        input.setText(groupName);
        input.setSelection(groupName.length());
        cancelBtn.setText("Delete");
        cancelBtn.setTextColor(0xFFFCA5A5);
        confirmBtn.setText("Rename");

        cancelBtn.setOnClickListener(v -> {
            groups.remove(groupName);
            saveGroupsPrefs();
            if (groupName.equals(activeGroup)) {
                activeGroup = groups.isEmpty() ? GROUP_ALL : groups.keySet().iterator().next();
            }
            renderGroupBar();
            refreshVisibleList();
            dismissSheet(dialog, card);
        });

        confirmBtn.setOnClickListener(v -> {
            String newName = input.getText().toString().trim();
            if (!newName.isEmpty() && !GROUP_ALL.equalsIgnoreCase(newName) && !newName.equals(groupName)) {
                List<String> pkgs = groups.remove(groupName);
                groups.put(newName, pkgs != null ? pkgs : new ArrayList<>());
                if (groupName.equals(activeGroup)) activeGroup = newName;
                saveGroupsPrefs();
                renderGroupBar();
                refreshVisibleList();
            }
            dismissSheet(dialog, card);
        });

        dialog.show();
    }

    private void showCreateGroupSheet(String initialPkg) {
        Dialog dialog = createBottomSheet(R.layout.sheet_input);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                            | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        View card = dialog.findViewById(R.id.sheetCard);
        EditText input = dialog.findViewById(R.id.sheetInputField);
        TextView cancelBtn = dialog.findViewById(R.id.sheetCancelBtn);
        TextView confirmBtn = dialog.findViewById(R.id.sheetConfirmBtn);

        cancelBtn.setOnClickListener(v -> dismissSheet(dialog, card));
        confirmBtn.setOnClickListener(v -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty() || GROUP_ALL.equalsIgnoreCase(name)) return;
            if (!groups.containsKey(name)) {
                groups.put(name, new ArrayList<>());
            }
            if (initialPkg != null && !groups.get(name).contains(initialPkg)) {
                groups.get(name).add(initialPkg);
            }
            saveGroupsPrefs();
            selectGroup(name);
            dismissSheet(dialog, card);
            Toast.makeText(this, "Group \"" + name + "\" ready", Toast.LENGTH_SHORT).show();
        });

        dialog.show();
        input.requestFocus();
    }

    private void launchApp(String packageName) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch == null) {
            Toast.makeText(this, "App is no longer available", Toast.LENGTH_SHORT).show();
            loadInstalledApps();
            return;
        }
        try {
            startActivity(launch);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open app", Toast.LENGTH_SHORT).show();
        }
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && searchInput != null) {
            imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
        }
    }
}
