/*!
 *  ◈ QuiNC — Nguyễn Cao Quí
 *  Role: Software Engineer & Creative Developer
 *  URL: https://qisngx.id.vn | Copyright © 2026 QuiNC
 */
package vn.id.qisngx.launcher;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Owns Square-Matrix bottom sheets: app actions (group toggle, hide/unhide, info)
 * and group management (create, rename, delete).
 */
public class SheetController {
    public interface Listener {
        void onGroupsChanged();
        void onGroupCreated(String name);
        void onGroupDeleted(String deletedName);
        void onGroupRenamed(String oldName, String newName);
        void onHiddenChanged();
        void onRequestToggleLock(AppItem item, Runnable onAuthenticated);
    }

    private static final String GROUP_ALL = "All";
    private static final String GROUP_HIDDEN = "Hidden";

    private final Activity activity;
    private final LauncherStore store;
    private final Listener listener;
    private final DecelerateInterpolator easeOut = new DecelerateInterpolator(2.2f);

    public SheetController(Activity activity, LauncherStore store, Listener listener) {
        this.activity = activity;
        this.store = store;
        this.listener = listener;
    }

    private Dialog createSheet(int layoutRes) {
        Dialog dialog = new Dialog(activity, R.style.SheetDialogTheme);
        dialog.setContentView(layoutRes);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        View backdrop = dialog.findViewById(R.id.sheetBackdrop);
        View card = dialog.findViewById(R.id.sheetCard);

        backdrop.setOnClickListener(v -> dismissSheet(dialog, card));
        card.setOnClickListener(v -> {});

        card.setTranslationY(460f);
        card.setAlpha(0f);
        dialog.setOnShowListener(d -> card.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(200)
                .setInterpolator(easeOut)
                .start());
        return dialog;
    }

    private void dismissSheet(Dialog dialog, View card) {
        card.animate()
                .translationY(420f)
                .alpha(0f)
                .setDuration(150)
                .setInterpolator(easeOut)
                .withEndAction(dialog::dismiss)
                .start();
    }

    public void showAppActions(AppItem item) {
        Dialog dialog = createSheet(R.layout.sheet_app_actions);
        View card = dialog.findViewById(R.id.sheetCard);
        float d = activity.getResources().getDisplayMetrics().density;

        int launches = store.getLaunchCount(item.packageName);
        String pkgMeta = launches > 0
                ? item.packageName + "  ·  " + launches + " opens"
                : item.packageName;

        ((ImageView) dialog.findViewById(R.id.sheetAppIcon)).setImageDrawable(item.icon);
        ((TextView) dialog.findViewById(R.id.sheetAppTitle)).setText(item.label);
        ((TextView) dialog.findViewById(R.id.sheetAppPkg)).setText(pkgMeta);

        LinearLayout groupList = dialog.findViewById(R.id.sheetGroupList);
        Map<String, List<String>> groups = store.getGroups();

        for (String gName : groups.keySet()) {
            List<String> pkgs = groups.get(gName);
            boolean inGroup = pkgs != null && pkgs.contains(item.packageName);

            TextView row = buildRow(d);
            updateToggleRow(row, gName, inGroup, "Added");
            row.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                if (pkgs == null) return;
                boolean nowIn;
                if (pkgs.contains(item.packageName)) {
                    pkgs.remove(item.packageName);
                    nowIn = false;
                } else {
                    pkgs.add(item.packageName);
                    nowIn = true;
                }
                store.saveGroups();
                listener.onGroupsChanged();
                updateToggleRow(row, gName, nowIn, "Added");
            });
            groupList.addView(row);
        }

        // Hide / Unhide unused app toggle
        TextView hideRow = buildRow(d);
        boolean hidden = store.isHidden(item.packageName);
        updateToggleRow(hideRow, hidden ? "Unhide app" : "Hide unused app", hidden, "Hidden");
        hideRow.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            boolean nowHidden = store.toggleHidden(item.packageName);
            listener.onHiddenChanged();
            Toast.makeText(activity, nowHidden ? "Moved to Hidden" : "Restored to launcher", Toast.LENGTH_SHORT).show();
            dismissSheet(dialog, card);
        });
        groupList.addView(hideRow);

        // Lock / Unlock app with Biometric / PIN
        TextView lockRow = buildRow(d);
        boolean locked = store.isLocked(item.packageName);
        updateToggleRow(lockRow, locked ? "Unlock app" : "Lock app (PIN/Bio)", locked, "Locked");
        lockRow.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
            if (locked) {
                // Require authentication before removing an active lock
                dismissSheet(dialog, card);
                listener.onRequestToggleLock(item, () -> {
                    store.toggleLocked(item.packageName);
                    Toast.makeText(activity, "App unlocked", Toast.LENGTH_SHORT).show();
                });
            } else {
                store.toggleLocked(item.packageName);
                updateToggleRow(lockRow, "Unlock app", true, "Locked");
                Toast.makeText(activity, "App locked with PIN/Biometric", Toast.LENGTH_SHORT).show();
                dismissSheet(dialog, card);
            }
        });
        groupList.addView(lockRow);

        dialog.findViewById(R.id.sheetNewGroupBtn).setOnClickListener(v -> {
            dismissSheet(dialog, card);
            showCreateGroup(item.packageName);
        });

        dialog.findViewById(R.id.sheetAppInfoBtn).setOnClickListener(v -> {
            dismissSheet(dialog, card);
            Intent info = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            info.setData(Uri.parse("package:" + item.packageName));
            activity.startActivity(info);
        });

        dialog.show();
    }

    public void showGroupActions(String groupName) {
        Dialog dialog = createSheet(R.layout.sheet_input);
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
            store.getGroups().remove(groupName);
            store.saveGroups();
            listener.onGroupDeleted(groupName);
            dismissSheet(dialog, card);
        });

        confirmBtn.setOnClickListener(v -> {
            String newName = input.getText().toString().trim();
            if (isValidGroupName(newName) && !newName.equals(groupName)) {
                List<String> pkgs = store.getGroups().remove(groupName);
                store.getGroups().put(newName, pkgs != null ? pkgs : new ArrayList<>());
                store.saveGroups();
                listener.onGroupRenamed(groupName, newName);
            }
            dismissSheet(dialog, card);
        });

        dialog.show();
    }

    public void showCreateGroup(String initialPkg) {
        Dialog dialog = createSheet(R.layout.sheet_input);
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
            if (!isValidGroupName(name)) return;
            Map<String, List<String>> groups = store.getGroups();
            if (!groups.containsKey(name)) {
                groups.put(name, new ArrayList<>());
            }
            if (initialPkg != null && !groups.get(name).contains(initialPkg)) {
                groups.get(name).add(initialPkg);
            }
            store.saveGroups();
            listener.onGroupCreated(name);
            dismissSheet(dialog, card);
            Toast.makeText(activity, "Group \"" + name + "\" ready", Toast.LENGTH_SHORT).show();
        });

        dialog.show();
        input.requestFocus();
    }

    private boolean isValidGroupName(String name) {
        return !name.isEmpty()
                && !GROUP_ALL.equalsIgnoreCase(name)
                && !GROUP_HIDDEN.equalsIgnoreCase(name);
    }

    private TextView buildRow(float density) {
        TextView row = new TextView(activity);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, (int) (46 * density));
        lp.bottomMargin = (int) (8 * density);
        row.setLayoutParams(lp);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding((int) (16 * density), 0, (int) (16 * density), 0);
        row.setTextSize(14f);
        return row;
    }

    private void updateToggleRow(TextView row, String label, boolean active, String activeTag) {
        row.setText(active ? label + "   ·   " + activeTag : label);
        row.setTextColor(active ? 0xFFFCA5A5 : 0xFFE4E4E7);
        row.setBackgroundResource(active ? R.drawable.bg_pill_active : R.drawable.bg_pill_surface);
    }
}
