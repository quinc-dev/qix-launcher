package vn.id.qisngx.launcher;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class AppAdapter extends BaseAdapter {
    private static final int TYPE_ROW = 0;
    private static final int TYPE_GRID = 1;

    private final LayoutInflater inflater;
    private final List<AppItem> visibleApps = new ArrayList<>();
    private boolean compactGrid = false;

    public AppAdapter(Context context) {
        this.inflater = LayoutInflater.from(context);
    }

    public void setCompactGrid(boolean compact) {
        if (this.compactGrid != compact) {
            this.compactGrid = compact;
            notifyDataSetChanged();
        }
    }

    public void setVisibleApps(List<AppItem> apps) {
        visibleApps.clear();
        visibleApps.addAll(apps);
        notifyDataSetChanged();
    }

    public int findIndexForLetter(String letter) {
        if (letter == null || letter.isEmpty()) return 0;
        String target = letter.toUpperCase(Locale.ROOT);
        for (int i = 0; i < visibleApps.size(); i++) {
            String label = visibleApps.get(i).label.trim();
            if (label.isEmpty()) continue;
            String first = label.substring(0, 1).toUpperCase(Locale.ROOT);
            if ("#".equals(target) && !Character.isLetter(first.charAt(0))) {
                return i;
            }
            if (first.compareTo(target) >= 0) {
                return i;
            }
        }
        return Math.max(0, visibleApps.size() - 1);
    }

    @Override
    public int getViewTypeCount() {
        return 2;
    }

    @Override
    public int getItemViewType(int position) {
        return compactGrid ? TYPE_GRID : TYPE_ROW;
    }

    @Override
    public int getCount() {
        return visibleApps.size();
    }

    @Override
    public AppItem getItem(int position) {
        return visibleApps.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            int layout = compactGrid ? R.layout.item_app_grid_compact : R.layout.item_app_row;
            convertView = inflater.inflate(layout, parent, false);
            holder = new ViewHolder();
            holder.icon = convertView.findViewById(R.id.appIcon);
            holder.label = convertView.findViewById(R.id.appLabel);
            holder.index = convertView.findViewById(R.id.appIndex);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }
        AppItem item = visibleApps.get(position);
        holder.icon.setImageDrawable(item.icon);
        holder.label.setText(item.label);
        if (holder.index != null) {
            holder.index.setText(String.format(Locale.US, "%02d", position + 1));
        }
        return convertView;
    }

    private static class ViewHolder {
        ImageView icon;
        TextView label;
        TextView index;
    }
}
