/*!
 *  ◈ QuiNC — Nguyễn Cao Quí
 *  Role: Software Engineer & Creative Developer
 *  URL: https://qisngx.id.vn | Copyright © 2026 QuiNC
 */
package vn.id.qisngx.launcher;

import android.app.Activity;
import android.app.KeyguardManager;
import android.app.role.RoleManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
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
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity implements SheetController.Listener {
    private static final String GROUP_ALL = "All";
    private static final String GROUP_HIDDEN = "Hidden";
    private static final String GROUP_PINNED = "Pinned";
    private static final int REQ_HOME_ROLE = 101;

    private LauncherStore store;
    private AppRepository repository;
    private SheetController sheets;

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
    private final DecelerateInterpolator easeOut = new DecelerateInterpolator(2.2f);
    private GestureDetector groupSwipeDetector;

    private String activeGroup = GROUP_PINNED;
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
                if (charging) {
                    batteryText.setTextColor(0xFF6EE7B7);
                    batteryText.setBackgroundResource(R.drawable.bg_pill_charging);
                } else if (pct <= 20) {
                    batteryText.setTextColor(0xFFEF4444);
                    batteryText.setBackgroundResource(R.drawable.bg_pill_active);
                } else {
                    batteryText.setTextColor(0xFFA1A1AA);
                    batteryText.setBackgroundResource(R.drawable.bg_pill_surface);
                }
                miniOrbit.setBatteryPct(pct);
                miniOrbit.setCharging(charging);
            }
        }
    };

    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            reloadApps();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        store = new LauncherStore(this);
        repository = new AppRepository(this);
        sheets = new SheetController(this, store, this);
        isCompactGrid = store.isCompactGrid();

        if (!store.getGroups().isEmpty() && !store.getGroups().containsKey(activeGroup)) {
            activeGroup = store.getGroups().keySet().iterator().next();
        }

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

        applyWindowInsets();
        bindViews();
        wireInteractions();

        registerReceiver(batteryReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        IntentFilter pkgFilter = new IntentFilter();
        pkgFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        pkgFilter.addDataScheme("package");
        registerReceiver(packageReceiver, pkgFilter);

        reloadApps();
    }

    private void applyWindowInsets() {
        View rootContent = findViewById(R.id.rootContent);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            float d = getResources().getDisplayMetrics().density;
            int padH = (int) (20 * d);
            int padR = (int) (12 * d);
            int baseV = (int) (12 * d);
            rootContent.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
                android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                int bottom = Math.max(bars.bottom, ime.bottom) + baseV;
                v.setPadding(padH, bars.top + baseV, padR, bottom);
                return insets;
            });
        }
    }

    private void bindViews() {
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

        appAdapter = new AppAdapter(this);
        appAdapter.setCompactGrid(isCompactGrid);
        appList.setAdapter(appAdapter);
        appGrid.setAdapter(appAdapter);
        syncViewModeUI();
    }

    private void wireInteractions() {
        clockTextArea.setOnClickListener(v -> {
            try {
                startActivity(new Intent(AlarmClock.ACTION_SHOW_ALARMS));
            } catch (Exception ignored) {}
        });

        viewModeBtn.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            isCompactGrid = !isCompactGrid;
            store.setCompactGrid(isCompactGrid);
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
            if (appMap.containsKey("vn.id.qisngx.clock")) launchApp("vn.id.qisngx.clock");
            else if (appMap.containsKey("app.screenclock")) launchApp("app.screenclock");
            else if (appMap.containsKey("com.flipqlo.screensaver")) launchApp("com.flipqlo.screensaver");
        });

        waveIndex.setOnLetterListener((letter, isTouching) -> {
            if (!searchInput.getText().toString().isEmpty()) {
                searchInput.setText("");
                hideKeyboard();
            }
            if (!GROUP_ALL.equals(activeGroup)) {
                activeGroup = GROUP_ALL;
                renderGroupBar();
                updateList(getVisibleAllApps());
            }
            int idx = appAdapter.findIndexForLetter(letter);
            if (isCompactGrid) appGrid.setSelection(idx);
            else appList.setSelectionFromTop(idx, 12);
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
                selectGroup(GROUP_ALL, 0);
            }
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                clearSearchBtn.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                applyFilter(s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void wireCollectionView(AbsListView view) {
        view.setOnItemClickListener((parent, itemView, position, id) ->
                launchApp(appAdapter.getItem(position).packageName));

        view.setOnItemLongClickListener((parent, itemView, position, id) -> {
            itemView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            sheets.showAppActions(appAdapter.getItem(position));
            return true;
        });

        view.setOnTouchListener((v, event) -> {
            groupSwipeDetector.onTouchEvent(event);
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                pressStartY = event.getY();
                int pos = view.pointToPosition((int) event.getX(), (int) event.getY());
                if (pos >= 0) {
                    View child = view.getChildAt(pos - view.getFirstVisiblePosition());
                    if (child != null) child.animate().scaleX(0.96f).scaleY(0.96f).setDuration(70).start();
                }
            } else if ((action == MotionEvent.ACTION_MOVE && Math.abs(event.getY() - pressStartY) > touchSlop)
                    || action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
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

    private void reloadApps() {
        repository.loadInstalledApps((items, map) -> {
            allApps.clear();
            allApps.addAll(items);
            appMap.clear();
            appMap.putAll(map);
            store.ensureDefaultGroups(appMap);
            renderGroupBar();
            refreshVisibleList();
        });
    }

    private List<AppItem> getVisibleAllApps() {
        List<AppItem> out = new ArrayList<>();
        for (AppItem item : allApps) {
            if (!store.isHidden(item.packageName)) out.add(item);
        }
        return out;
    }

    private List<AppItem> getHiddenApps() {
        List<AppItem> out = new ArrayList<>();
        for (AppItem item : allApps) {
            if (store.isHidden(item.packageName)) out.add(item);
        }
        return out;
    }

    private void renderGroupBar() {
        groupBar.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (String name : store.getGroups().keySet()) {
            addGroupPill(name, name.equals(activeGroup), d, true);
        }
        addGroupPill(GROUP_ALL, GROUP_ALL.equals(activeGroup), d, false);
        if (!store.getHiddenPackages().isEmpty() || GROUP_HIDDEN.equals(activeGroup)) {
            addGroupPill(GROUP_HIDDEN, GROUP_HIDDEN.equals(activeGroup), d, false);
        }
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
        tv.setOnClickListener(v -> selectGroup(name, 0));
        if (editable) {
            tv.setOnLongClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                sheets.showGroupActions(name);
                return true;
            });
        }
        groupBar.addView(tv);
    }

    private void addAddGroupPill(float d) {
        TextView tv = new TextView(this);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, (int) (36 * d)));
        tv.setGravity(Gravity.CENTER);
        tv.setPadding((int) (14 * d), 0, (int) (14 * d), 0);
        tv.setText("+ Group");
        tv.setTextSize(12f);
        tv.setTextColor(0xFF71717A);
        tv.setBackgroundResource(R.drawable.bg_pill_surface);
        tv.setOnClickListener(v -> sheets.showCreateGroup(null));
        groupBar.addView(tv);
    }

    private void stepGroup(int delta) {
        List<String> order = new ArrayList<>(store.getGroups().keySet());
        order.add(GROUP_ALL);
        if (!store.getHiddenPackages().isEmpty()) order.add(GROUP_HIDDEN);
        int cur = Math.max(0, order.indexOf(activeGroup));
        int next = (cur + delta + order.size()) % order.size();
        groupBar.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        selectGroup(order.get(next), delta);
    }

    private void selectGroup(String name, int dir) {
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

    private void refreshVisibleList() {
        if (GROUP_ALL.equals(activeGroup)) {
            updateList(getVisibleAllApps());
            return;
        }
        if (GROUP_HIDDEN.equals(activeGroup)) {
            updateList(getHiddenApps());
            return;
        }
        List<String> pkgs = store.getGroups().get(activeGroup);
        List<AppItem> list = new ArrayList<>();
        if (pkgs != null) {
            for (String p : pkgs) {
                AppItem item = appMap.get(p);
                if (item != null && !store.isHidden(p)) list.add(item);
            }
        }
        // Smart frecency ranking inside Pinned & custom groups
        store.sortByFrecency(list);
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
            if (store.isHidden(item.packageName) && !GROUP_HIDDEN.equals(activeGroup)) continue;
            if (item.label.toLowerCase(Locale.ROOT).contains(q)) filtered.add(item);
        }
        store.sortByFrecency(filtered);
        updateList(filtered);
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
            } else if (GROUP_HIDDEN.equals(activeGroup)) {
                emptyTitle.setText("No hidden apps");
                emptySubtitle.setText("Long-press any app to hide unused ones.");
                emptyActionBtn.setText("Browse All Apps");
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

    private void launchApp(String packageName) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch == null) {
            Toast.makeText(this, "App is no longer available", Toast.LENGTH_SHORT).show();
            reloadApps();
            return;
        }
        if (store.isLocked(packageName)) {
            AppItem item = appMap.get(packageName);
            String title = item != null ? "Unlock " + item.label : "Unlock app";
            authenticateThen(title, () -> startLaunchIntent(packageName, launch));
            return;
        }
        startLaunchIntent(packageName, launch);
    }

    private void startLaunchIntent(String packageName, Intent launch) {
        try {
            store.recordLaunch(packageName);
            startActivity(launch);
        } catch (Exception e) {
            Toast.makeText(this, "Cannot open app", Toast.LENGTH_SHORT).show();
        }
    }

    @SuppressWarnings("deprecation")
    private void authenticateThen(String title, Runnable onSuccess) {
        KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
        if (km == null || !km.isDeviceSecure()) {
            Toast.makeText(this, "Set a screen lock PIN/Fingerprint first", Toast.LENGTH_SHORT).show();
            onSuccess.run();
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            BiometricPrompt.Builder builder = new BiometricPrompt.Builder(this)
                    .setTitle(title)
                    .setSubtitle("Verify identity to continue");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG
                                | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
            } else {
                builder.setDeviceCredentialAllowed(true);
            }
            BiometricPrompt prompt = builder.build();
            CancellationSignal signal = new CancellationSignal();
            prompt.authenticate(signal, getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                    onSuccess.run();
                }
                @Override
                public void onAuthenticationError(int errorCode, CharSequence errString) {
                    if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED
                            && errorCode != BiometricPrompt.BIOMETRIC_ERROR_CANCELED) {
                        Toast.makeText(MainActivity.this, errString, Toast.LENGTH_SHORT).show();
                    }
                }
            });
        } else {
            onSuccess.run();
        }
    }

    private void syncViewModeUI() {
        viewModeBtn.setImageResource(isCompactGrid ? R.drawable.ic_list_rows : R.drawable.ic_grid_square);
        viewModeBtn.setBackgroundResource(isCompactGrid ? R.drawable.bg_pill_active : R.drawable.bg_pill_surface);
    }

    private void updateDefaultPromptVisibility() {
        boolean isDefault = false;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            RoleManager rm = getSystemService(RoleManager.class);
            isDefault = rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && rm.isRoleHeld(RoleManager.ROLE_HOME);
        } else {
            Intent homeIntent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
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
                    startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), REQ_HOME_ROLE);
                    return;
                } catch (Exception ignored) {}
            }
        }
        startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && searchInput != null) imm.hideSoftInputFromWindow(searchInput.getWindowToken(), 0);
    }

    // SheetController.Listener
    @Override public void onGroupsChanged() { refreshVisibleList(); }
    @Override public void onGroupCreated(String name) { selectGroup(name, 0); }
    @Override public void onGroupDeleted(String deletedName) {
        if (deletedName.equals(activeGroup)) {
            activeGroup = store.getGroups().isEmpty() ? GROUP_ALL : store.getGroups().keySet().iterator().next();
        }
        renderGroupBar();
        refreshVisibleList();
    }
    @Override public void onGroupRenamed(String oldName, String newName) {
        if (oldName.equals(activeGroup)) activeGroup = newName;
        renderGroupBar();
        refreshVisibleList();
    }
    @Override public void onHiddenChanged() {
        if (GROUP_HIDDEN.equals(activeGroup) && store.getHiddenPackages().isEmpty()) {
            activeGroup = store.getGroups().containsKey(GROUP_PINNED) ? GROUP_PINNED : GROUP_ALL;
        }
        renderGroupBar();
        refreshVisibleList();
    }
    @Override public void onRequestToggleLock(AppItem item, Runnable onAuthenticated) {
        authenticateThen("Remove lock: " + item.label, onAuthenticated);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (searchInput != null && !searchInput.getText().toString().isEmpty()) {
            searchInput.setText("");
            hideKeyboard();
        }
        if (!GROUP_PINNED.equals(activeGroup) && store.getGroups().containsKey(GROUP_PINNED)) {
            selectGroup(GROUP_PINNED, 0);
        }
    }

    @Override protected void onResume() { super.onResume(); updateDefaultPromptVisibility(); refreshVisibleList(); }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_HOME_ROLE) updateDefaultPromptVisibility();
    }
    @Override public void onBackPressed() {
        if (!searchInput.getText().toString().isEmpty()) {
            searchInput.setText("");
            hideKeyboard();
        } else if (!GROUP_PINNED.equals(activeGroup) && store.getGroups().containsKey(GROUP_PINNED)) {
            selectGroup(GROUP_PINNED, 0);
        }
    }
    @Override protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(batteryReceiver);
            unregisterReceiver(packageReceiver);
        } catch (IllegalArgumentException ignored) {}
        repository.shutdown();
    }
}
