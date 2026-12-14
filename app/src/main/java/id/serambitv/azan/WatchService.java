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

import java.time.LocalDateTime;

public class WatchService extends AccessibilityService {
    static final String TAG = "SerambiTV";
    static final String TEST = "id.serambitv.azan.TEST";

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Schedule schedule = Schedule.parse("");
    private long loaded = -1;
    private long lastUpdate;
    private android.net.ConnectivityManager.NetworkCallback network;
    private Remote remote;
    // Disimpan di field: SharedPreferences hanya memegang pendengar secara lemah.
    private final SharedPreferences.OnSharedPreferenceChangeListener prefChanged = (p, key) -> {
        if ("remote".equals(key)) remote = Remote.sync(this, remote);
    };

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            check();
            handler.postDelayed(this, 1000);
        }
    };

    private final BroadcastReceiver test = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            String p = i.getStringExtra("prayer");
            // "ramadan" untuk mencoba tampilan Ramadan di luar bulannya.
            // Nama yang salah akan menjatuhkan aplikasi, dan layanan azan ikut mati.
            if (p != null && !p.matches("SUBUH|DZUHUR|ASHAR|MAGHRIB|ISYA|IMSAK")) return;
            show(p == null ? "DZUHUR" : p, i.getBooleanExtra("ramadan", false));
        }
    };

    // Di bawah Android 13 tidak ada bendera exported; penerima ini sudah dibatasi izin DUMP.
    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag")
    @Override protected void onServiceConnected() {
        // Perbarui jadwal setiap kali TV tersambung ke internet.
        network = new android.net.ConnectivityManager.NetworkCallback() {
            @Override public void onAvailable(android.net.Network n) { handler.post(WatchService.this::refresh); }
        };
        ((android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE)).registerDefaultNetworkCallback(network);
        IntentFilter f = new IntentFilter(TEST);
        // Hanya pengirim berizin DUMP (shell adb) yang boleh memaksa azan.
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(test, f, android.Manifest.permission.DUMP, null, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(test, f, android.Manifest.permission.DUMP, null);
        }
        Updater.prefs(this).registerOnSharedPreferenceChangeListener(prefChanged);
        remote = Remote.sync(this, remote);
        handler.removeCallbacks(tick);
        handler.post(tick);
        Log.i(TAG, "layanan aktif");
    }

    private void check() {
        // Hanya saat TV menyala; TV tidak dibangunkan.
        if (!((PowerManager) getSystemService(POWER_SERVICE)).isInteractive()) return;
        Mode mode = Mode.saved(this);
        if (mode == null || !mode.azan()) return;
        // TV yang menyala terus tetap diperbarui tiap 6 jam.
        if (System.currentTimeMillis() - lastUpdate > 6 * 3600_000L) refresh();
        long modified = Updater.file(this).lastModified();
        if (modified != loaded) {
            loaded = modified;
            schedule = Schedule.parse(Updater.read(this));
        }
        SharedPreferences prefs = Updater.prefs(this);
        LocalDateTime now = LocalDateTime.now(Kemenag.zone(prefs.getString("prov", "")));
        // Saat Ramadan, imsak ikut diingatkan (tanpa azan).
        String imsak = schedule.imsakDue(now, prefs.getString("lastImsak", ""));
        if (imsak != null && Hijri.isRamadan(now.toLocalDate(), Hijri.saved(this))) {
            prefs.edit().putString("lastImsak", imsak).commit();
            show("IMSAK", false);
            return;
        }
        Schedule.Due due = schedule.due(now, prefs.getString("lastKey", ""));
        if (due == null) return;
        // Disimpan lebih dulu agar tidak dobel kalau layanan dimulai ulang.
        prefs.edit().putString("lastKey", due.key).commit();
        show(due.prayer.name(), Hijri.isRamadan(now.toLocalDate(), Hijri.saved(this)));
    }

    private void show(String prayer, boolean ramadan) {
        if (!((PowerManager) getSystemService(POWER_SERVICE)).isInteractive()) return;
        Log.i(TAG, "azan " + prayer);
        wakeFromScreensaver();
        Intent adzan = new Intent(this, AdzanActivity.class)
                .putExtra("prayer", prayer)
                .putExtra("ramadan", ramadan)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        handler.postDelayed(() -> startActivity(adzan), 800);
    }

    // Screensaver menutupi layar azan, jadi diakhiri dulu. TV yang standby tidak sampai ke sini.
    @SuppressWarnings("deprecation")
    private void wakeFromScreensaver() {
        ((PowerManager) getSystemService(POWER_SERVICE))
                .newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "serambitv:adzan")
                .acquire(5000);
    }

    private void refresh() {
        // Jaringan yang putus-sambung tidak memicu unduhan beruntun.
        if (System.currentTimeMillis() - lastUpdate < 10 * 60_000L) return;
        lastUpdate = System.currentTimeMillis();
        new Thread(() -> {
            // Kalau gagal, coba lagi 10 menit kemudian.
            if (!Updater.update(getApplicationContext())) handler.post(() -> lastUpdate -= 6 * 3600_000L - 10 * 60_000L);
        }).start();
    }

    @Override public void onDestroy() {
        Updater.prefs(this).unregisterOnSharedPreferenceChangeListener(prefChanged);
        if (remote != null) remote.stop();
        remote = null;
        handler.removeCallbacks(tick);
        if (network != null) ((android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE)).unregisterNetworkCallback(network);
        try { unregisterReceiver(test); } catch (IllegalArgumentException ignored) { }
        super.onDestroy();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }

    @Override public void onInterrupt() { }
}
