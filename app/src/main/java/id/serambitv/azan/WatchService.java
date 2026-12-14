// Pola diadaptasi dari Afnon (egyjs and Afnon contributors, MIT). Lihat THIRD_PARTY.md.
package id.serambitv.azan;

import android.accessibilityservice.AccessibilityService;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

public class WatchService extends AccessibilityService {
    static final String TAG = "SerambiTV";
    static final String TEST = "id.serambitv.azan.TEST";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Schedule schedule;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            check();
            handler.postDelayed(this, 1000);
        }
    };

    private final BroadcastReceiver test = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String p = i.getStringExtra("prayer");
            call(p == null ? Schedule.Prayer.DZUHUR : Schedule.Prayer.valueOf(p));
        }
    };

    @Override protected void onServiceConnected() {
        schedule = Schedule.parse(readAsset("jadwal.csv"));
        IntentFilter f = new IntentFilter(TEST);
        // Hanya pengirim berizin DUMP (shell adb) yang boleh memaksa azan.
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(test, f, android.Manifest.permission.DUMP, null, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(test, f, android.Manifest.permission.DUMP, null);
        }
        handler.removeCallbacks(tick);
        handler.post(tick);
        Log.i(TAG, "layanan aktif");
    }

    private void check() {
        // Hanya saat TV menyala; TV tidak dibangunkan.
        if (!((PowerManager) getSystemService(POWER_SERVICE)).isInteractive()) return;
        SharedPreferences prefs = getSharedPreferences("azan", MODE_PRIVATE);
        Schedule.Due due = schedule.due(LocalDateTime.now(), prefs.getString("lastKey", ""));
        if (due == null) return;
        // Disimpan lebih dulu agar tidak dobel kalau layanan dimulai ulang.
        prefs.edit().putString("lastKey", due.key).commit();
        call(due.prayer);
    }

    private void call(Schedule.Prayer prayer) {
        if (!((PowerManager) getSystemService(POWER_SERVICE)).isInteractive()) return;
        Log.i(TAG, "azan " + prayer);
        startActivity(new Intent(this, AdzanActivity.class)
                .putExtra("prayer", prayer.name())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private String readAsset(String name) {
        try (InputStream in = getAssets().open(name)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            Log.w(TAG, "jadwal tidak terbaca", e);
            return "";
        }
    }

    @Override public void onDestroy() {
        handler.removeCallbacks(tick);
        try { unregisterReceiver(test); } catch (IllegalArgumentException ignored) { }
        super.onDestroy();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }

    @Override public void onInterrupt() { }
}
