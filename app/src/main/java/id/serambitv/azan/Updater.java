package id.serambitv.azan;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/** Mengunduh jadwal wilayah terpilih dan menyimpannya untuk dipakai tanpa internet. */
final class Updater {
    static File file(Context c) {
        return new File(c.getFilesDir(), "jadwal.csv");
    }

    static String read(Context c) {
        try {
            return new String(Files.readAllBytes(file(c).toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("azan", Context.MODE_PRIVATE);
    }

    static synchronized boolean update(Context c) {
        String prov = prefs(c).getString("prov", "");
        String city = prefs(c).getString("kabko", "");
        if (prov.isEmpty() || city.isEmpty()) return false;
        try {
            Kemenag.Item p = Kemenag.find(Kemenag.provinces(), prov);
            Kemenag.Item k = Kemenag.find(Kemenag.cities(p.id), city);
            LocalDate today = LocalDate.now(Kemenag.zone(prov));
            List<String> fresh = new ArrayList<>(Kemenag.month(p.id, k.id, YearMonth.from(today)));
            for (int i = 1; i <= 2; i++) {
                try {
                    fresh.addAll(Kemenag.month(p.id, k.id, YearMonth.from(today).plusMonths(i)));
                } catch (Exception e) {
                    Log.w(WatchService.TAG, "bulan berikutnya belum terunduh", e);
                }
            }
            // Wilayah bisa diganti selagi mengunduh; hasil lama dibuang.
            if (!prov.equals(prefs(c).getString("prov", "")) || !city.equals(prefs(c).getString("kabko", ""))) return false;
            File tmp = new File(c.getFilesDir(), "jadwal.tmp");
            Files.write(tmp.toPath(), Kemenag.merge(read(c), fresh, today).getBytes(StandardCharsets.UTF_8));
            if (!tmp.renameTo(file(c))) throw new IOException("gagal menyimpan jadwal");
            prefs(c).edit().putLong("diperbarui", System.currentTimeMillis()).apply();
            Log.i(WatchService.TAG, "jadwal diperbarui: " + city + ", " + fresh.size() + " hari");
            return true;
        } catch (Exception e) {
            // Jadwal tersimpan tetap dipakai.
            Log.w(WatchService.TAG, "jadwal gagal diperbarui", e);
            return false;
        }
    }
}
