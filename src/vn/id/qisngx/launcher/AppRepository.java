/*!
 *  ◈ QuiNC — Nguyễn Cao Quí
 *  Role: Software Engineer & Creative Developer
 *  URL: https://qisngx.id.vn | Copyright © 2026 QuiNC
 */
package vn.id.qisngx.launcher;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Loads launchable apps off the UI thread with monotonic version ordering
 * so rapid package broadcasts never overwrite newer snapshots.
 */
public class AppRepository {
    public interface Callback {
        void onLoaded(List<AppItem> sortedApps, Map<String, AppItem> appMap);
    }

    private final Context context;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final AtomicInteger loadVersion = new AtomicInteger(0);

    public AppRepository(Context context) {
        this.context = context.getApplicationContext();
    }

    public void loadInstalledApps(Callback callback) {
        final int version = loadVersion.incrementAndGet();
        final String selfPkg = context.getPackageName();

        executor.execute(() -> {
            PackageManager pm = context.getPackageManager();
            Intent intent = new Intent(Intent.ACTION_MAIN, null);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> resolved = pm.queryIntentActivities(intent, 0);

            List<AppItem> items = new ArrayList<>();
            Map<String, AppItem> map = new HashMap<>();

            for (ResolveInfo ri : resolved) {
                if (ri.activityInfo == null) continue;
                String pkg = ri.activityInfo.packageName;
                if (pkg.equals(selfPkg) || map.containsKey(pkg)) continue;
                CharSequence labelSeq = ri.loadLabel(pm);
                String label = labelSeq != null ? labelSeq.toString().trim() : pkg;
                if (label.isEmpty()) label = pkg;
                AppItem item = new AppItem(pkg, label, ri.loadIcon(pm));
                items.add(item);
                map.put(pkg, item);
            }

            Collections.sort(items, Comparator.comparing(a -> a.label.toLowerCase(Locale.ROOT)));

            if (version != loadVersion.get()) return;
            mainHandler.post(() -> {
                if (version == loadVersion.get()) {
                    callback.onLoaded(items, map);
                }
            });
        });
    }

    public void shutdown() {
        loadVersion.incrementAndGet();
        executor.shutdownNow();
    }
}
