package id.serambitv.azan;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Menu utama tanpa iklan: jam, jadwal salat, dan aplikasi. */
public class HomeActivity extends Activity {
    private static final int COLUMNS = 5;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView clock, date, next, times;
    private LinearLayout grid;
    private String shown = "";

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            update();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(40), dp(24), dp(40), dp(24));
        page.setClipChildren(false);

        LinearLayout top = new LinearLayout(this);
        LinearLayout left = column(Gravity.START);
        clock = text(left, 56);
        date = text(left, 18);
        LinearLayout right = column(Gravity.END);
        next = text(right, 26);
        times = text(right, 17);
        top.addView(left, new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(right, new LinearLayout.LayoutParams(0, -2, 2));
        page.addView(top);

        ScrollView scroll = new ScrollView(this);
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(dp(8), dp(16), dp(8), dp(16));
        grid.setClipChildren(false);
        scroll.addView(grid);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        page.setBackgroundColor(Color.rgb(8, 40, 32));
        setContentView(page);
    }

    @Override protected void onResume() {
        super.onResume();
        apps();
        handler.post(tick);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(tick);
        super.onPause();
    }

    // Ini menu utama, jadi Back tidak menutupnya.
    @Override public void onBackPressed() { }

    private void update() {
        String prov = Updater.prefs(this).getString("prov", "");
        LocalDateTime now = LocalDateTime.now(Kemenag.zone(prov));
        Locale id = new Locale("id", "ID");
        set(clock, now.format(DateTimeFormatter.ofPattern("HH:mm")));
        set(date, now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", id)));
        Schedule s = Schedule.parse(Updater.read(this));
        LocalTime[] t = s.times(now.toLocalDate());
        Schedule.Next n = s.next(now);
        if (t == null || n == null) {
            set(next, "Jadwal salat belum ada");
            set(times, "Buka Azan & lokasi untuk memilih kota");
            return;
        }
        set(next, name(n.prayer) + " " + n.at.toLocalTime() + " · " + Schedule.countdown(Duration.between(now, n.at)) + " lagi");
        StringBuilder line = new StringBuilder();
        for (Schedule.Prayer p : Schedule.Prayer.values()) line.append("   ").append(name(p)).append(' ').append(t[p.ordinal()]);
        set(times, Updater.prefs(this).getString("kabko", "") + "\n" + line.toString().trim());
    }

    // Teks hanya diganti bila berubah, supaya layar tidak digambar ulang tiap detik.
    private static void set(TextView view, String text) {
        if (!text.contentEquals(view.getText())) view.setText(text);
    }

    private static String name(Schedule.Prayer p) {
        return p.name().charAt(0) + p.name().substring(1).toLowerCase(Locale.ROOT);
    }

    /** Disusun ulang hanya bila daftar aplikasi berubah, agar fokus tidak melompat. */
    private void apps() {
        PackageManager pm = getPackageManager();
        Map<String, ResolveInfo> found = new LinkedHashMap<>();
        for (String category : new String[] { Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER }) {
            for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(category), 0)) {
                String pkg = r.activityInfo.packageName;
                if (!pkg.equals(getPackageName()) && !found.containsKey(pkg)) found.put(pkg, r);
            }
        }
        if (found.keySet().toString().equals(shown)) return;
        shown = found.keySet().toString();
        grid.removeAllViews();
        java.util.List<ResolveInfo> list = new java.util.ArrayList<>(found.values());
        list.sort((a, b) -> a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));
        LinearLayout row = null;
        int count = 0;
        for (ResolveInfo r : list) {
            if (count % COLUMNS == 0) row = row();
            Intent open = new Intent(Intent.ACTION_MAIN)
                    .setComponent(new ComponentName(r.activityInfo.packageName, r.activityInfo.name));
            Drawable banner = r.activityInfo.loadBanner(pm);
            tile(row, banner != null ? banner : r.loadIcon(pm), banner != null ? null : r.loadLabel(pm), open);
            count++;
        }
        if (count % COLUMNS == 0) row = row();
        tile(row, null, "Azan & lokasi", new Intent(this, MainActivity.class));
        count++;
        if (count % COLUMNS == 0) row = row();
        tile(row, null, "Setelan TV", new Intent(Settings.ACTION_SETTINGS));
        if (grid.getChildCount() > 0) ((LinearLayout) grid.getChildAt(0)).getChildAt(0).requestFocus();
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        row.setClipChildren(false);
        grid.addView(row);
        return row;
    }

    private void tile(LinearLayout row, Drawable image, CharSequence label, Intent open) {
        LinearLayout tile = column(Gravity.CENTER);
        tile.setGravity(Gravity.CENTER);
        tile.setFocusable(true);
        tile.setClickable(true);
        tile.setBackground(box(false));
        if (image != null) {
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(image);
            tile.addView(icon, label == null ? new LinearLayout.LayoutParams(-1, -1)
                    : new LinearLayout.LayoutParams(dp(40), dp(40)));
        }
        if (label != null) {
            TextView t = text(tile, 14);
            t.setText(label);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine();
        }
        tile.setOnFocusChangeListener((v, focused) -> {
            v.setBackground(box(focused));
            v.animate().scaleX(focused ? 1.1f : 1f).scaleY(focused ? 1.1f : 1f).setDuration(100).start();
        });
        tile.setOnClickListener(v -> {
            try {
                startActivity(open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (RuntimeException e) {
                android.widget.Toast.makeText(this, "Tidak bisa dibuka", android.widget.Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(160), dp(90));
        lp.setMargins(dp(8), dp(8), dp(8), dp(8));
        row.addView(tile, lp);
    }

    private GradientDrawable box(boolean focused) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(Color.rgb(20, 70, 56));
        d.setCornerRadius(dp(8));
        if (focused) d.setStroke(dp(3), Color.WHITE);
        return d;
    }

    private LinearLayout column(int gravity) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(gravity);
        c.setPadding(dp(3), dp(3), dp(3), dp(3));
        return c;
    }

    private TextView text(LinearLayout parent, int size) {
        TextView t = new TextView(this);
        t.setTextColor(Color.WHITE);
        t.setTextSize(size);
        t.setGravity(parent.getGravity() & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK);
        parent.addView(t);
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
