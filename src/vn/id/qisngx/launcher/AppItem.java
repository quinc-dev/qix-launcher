package vn.id.qisngx.launcher;

import android.graphics.drawable.Drawable;

public class AppItem {
    public final String packageName;
    public final String label;
    public final Drawable icon;

    public AppItem(String packageName, String label, Drawable icon) {
        this.packageName = packageName;
        this.label = label;
        this.icon = icon;
    }
}
