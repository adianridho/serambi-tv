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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
        SharedPreferences p = prefs(c);
        Negara negara = Negara.saved(p);
        if (Negara.wilayah(p).isEmpty()) return false;
        String tanda = Negara.tanda(p);
        // Ralat jadwal dan koreksi Hijriah dari repo, berlaku juga saat sumber resmi tidak terjangkau.
        Pembaruan repo = Pasang.tarik(c);
        terapkanHijriah(p, repo, Hijri.lembaga(p));
        try {
            LocalDate today = LocalDate.now(Negara.zona(c));
            List<String> fresh;
            Map<LocalDate, int[]> hijriah = new HashMap<>();
            if (negara == Negara.MY) fresh = SumberJadwal.unduhMalaysia(p.getString("zona_my", ""), today, hijriah);
            else if (negara == Negara.SG) fresh = SumberJadwal.unduhSingapura();
            else if (negara == Negara.BN) fresh = SumberJadwal.unduhBrunei(p.getString("distrik_bn", ""), hijriah);
            else if ("MD".equals(Hijri.lembaga(p))) fresh = SumberJadwal.unduhKhgt(p.getString("kabko", ""), today);
            else fresh = indonesia(p.getString("prov", ""), p.getString("kabko", ""), today);
            simpanHijriah(p, negara, hijriah);
            // Bulan jauh sebelum hari ini tidak perlu diperiksa.
            String min = today.minusDays(3).toString();
            List<String> baru = new ArrayList<>();
            for (String baris : fresh) if (baris.compareTo(min) >= 0) baru.add(baris);
            baru = SumberJadwal.betulkan(baru);
            if (baru.isEmpty()) throw new IOException("sumber tidak berisi jadwal mendatang");
            // Wilayah bisa diganti selagi mengunduh; hasil lama dibuang.
            if (!tanda.equals(Negara.tanda(p))) return false;
            File tmp = new File(c.getFilesDir(), "jadwal.tmp");
            // Jadwal wilayah lain tidak boleh tercampur.
            String lama = tanda.equals(p.getString("jadwal_tanda", tanda)) ? read(c) : "";
            String gabung = Kemenag.merge(lama, baru, today);
            if (repo != null) gabung = Kemenag.merge(gabung, repo.jadwal(tanda), today);
            Files.write(tmp.toPath(), gabung.getBytes(StandardCharsets.UTF_8));
            if (!tmp.renameTo(file(c))) throw new IOException("gagal menyimpan jadwal");
            p.edit().putLong("diperbarui", System.currentTimeMillis()).putString("jadwal_tanda", tanda).apply();
            Log.i(WatchService.TAG, "jadwal diperbarui: " + tanda + ", " + baru.size() + " hari");
            return true;
        } catch (Exception e) {
            // Jadwal tersimpan tetap dipakai.
            Log.w(WatchService.TAG, "jadwal gagal diperbarui", e);
            ralat(c, repo, tanda);
            return false;
        }
    }

    private static void ralat(Context c, Pembaruan repo, String tanda) {
        if (repo == null || repo.jadwal(tanda).isEmpty() || !tanda.equals(prefs(c).getString("jadwal_tanda", ""))) return;
        try {
            String gabung = Kemenag.merge(read(c), repo.jadwal(tanda), LocalDate.now(Negara.zona(c)));
            Files.write(file(c).toPath(), gabung.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Log.w(WatchService.TAG, "ralat jadwal gagal disimpan", e);
        }
    }

    /** Tanggal Hijriah resmi yang ikut terunduh bersama jadwal (Malaysia dan Brunei). */
    private static void simpanHijriah(SharedPreferences p, Negara negara, Map<LocalDate, int[]> hijriah) {
        if (hijriah.isEmpty()) return;
        String kunci = "kal_" + negara.name();
        Map<Integer, LocalDate> awal = Kalender.dariTeks(p.getString(kunci, ""));
        awal.putAll(Kalender.dariHarian(hijriah));
        String teks = Kalender.keTeks(awal);
        if (!teks.equals(p.getString(kunci, ""))) p.edit().putString(kunci, teks).apply();
    }

    // Hanya saat angka di repo berubah, supaya pilihan manual sesudahnya tidak ditimpa terus.
    private static void terapkanHijriah(SharedPreferences p, Pembaruan repo, String lembaga) {
        Integer geser = repo == null ? null : repo.hijriah.get(lembaga);
        if (geser == null || geser == p.getInt("hijriah_repo", 0)) return;
        p.edit().putInt("hijriah_repo", geser).putInt("hijriah", geser).apply();
    }

    private static List<String> indonesia(String prov, String city, LocalDate today) throws Exception {
        Kemenag.Item p = Kemenag.find(Kemenag.provinces(), prov);
        Kemenag.Item k = Kemenag.find(Kemenag.cities(p.id), city);
        List<String> fresh = new ArrayList<>(Kemenag.month(p.id, k.id, YearMonth.from(today)));
        for (int i = 1; i <= 2; i++) {
            try {
                fresh.addAll(Kemenag.month(p.id, k.id, YearMonth.from(today).plusMonths(i)));
            } catch (Exception e) {
                Log.w(WatchService.TAG, "bulan berikutnya belum terunduh", e);
            }
        }
        return fresh;
    }
}
