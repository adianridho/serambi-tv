package id.serambitv.azan;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;

/**
 * Tanggal dan hari besar Hijriah menurut kalender lembaga yang dipakai ({@link Kalender}),
 * ditambah koreksi manual -2..+2 hari.
 */
final class Hijri {
    static final int[] CORRECTIONS = { -2, -1, 0, 1, 2 };
    private static final String[] MONTHS = { "Muharam", "Safar", "Rabiulawal", "Rabiulakhir", "Jumadilawal",
            "Jumadilakhir", "Rajab", "Syakban", "Ramadan", "Syawal", "Zulkaidah", "Zulhijah" };

    /** Enam hari besar, dengan bulan dan tanggal Hijriahnya. */
    enum Momen {
        TAHUN_BARU(1, 1), MAULID(3, 12), ISRA_MIKRAJ(7, 27), NUZULUL_QURAN(9, 17), IDULFITRI(10, 1), IDULADHA(12, 10);

        private final int bulan, tanggal;

        Momen(int bulan, int tanggal) {
            this.bulan = bulan;
            this.tanggal = tanggal;
        }
    }

    static final class Hitung {
        final Momen momen;
        final int hari;

        Hitung(Momen momen, int hari) {
            this.momen = momen;
            this.hari = hari;
        }
    }

    /** Hari besar terdekat, hari ini termasuk (hari = 0). */
    static Hitung terdekat(LocalDate today, Kalender k) {
        for (int n = 0; n < 400; n++) {
            int[] h = k.of(today.plusDays(n));
            for (Momen m : Momen.values()) if (h[1] == m.bulan && h[2] == m.tanggal) return new Hitung(m, n);
        }
        return null;
    }

    /** Hari menuju 1 Ramadan, atau -1 selama Ramadan. */
    static int hariKeRamadan(LocalDate today, Kalender k) {
        if (isRamadan(today, k)) return -1;
        for (int n = 1; n < 400; n++) if (k.of(today.plusDays(n))[1] == 9) return n;
        return -1;
    }

    private static Kalender tersimpan;
    private static String tersimpanKunci;

    /** Lembaga yang kalendernya berlaku untuk pilihan negara dan lembaga saat ini. */
    static String lembaga(SharedPreferences p) {
        return Kalender.id(Negara.saved(p), ""); // satu penetapan per negara; pilihan NU/Muhammadiyah dimatikan
    }

    /** Tabel lembaga, lalu data terunduh, lalu pengumuman dari repo, lalu koreksi manual. */
    static synchronized Kalender saved(Context c) {
        SharedPreferences p = Updater.prefs(c);
        String id = lembaga(p);
        String unduhan = p.getString("kal_" + id, "");
        String repo = p.getString("pembaruan_json", "");
        int koreksi = p.getInt("hijriah", 0);
        String kunci = id + "|" + koreksi + "|" + unduhan + "|" + repo;
        if (!kunci.equals(tersimpanKunci)) {
            Kalender k = Kalender.dasar(id).tambah(Kalender.dariTeks(unduhan));
            Pembaruan u = Pasang.tersimpan(c);
            if (u != null) k = k.tambah(u.bulan(id));
            tersimpan = k.geser(koreksi);
            tersimpanKunci = kunci;
        }
        return tersimpan;
    }

    static String label(LocalDate day, Kalender k) {
        return label(day, k, MONTHS);
    }

    static String label(LocalDate day, Kalender k, String[] bulan) {
        int[] h = k.of(day);
        return h[2] + " " + bulan[h[1] - 1] + " " + h[0] + " H";
    }

    private static final String[] DAYS = { "Itsnain", "Tsulasa", "Arbiaa", "Khamis", "Jumat", "Sabtu", "Ahad" };

    /** Nama hari Islam dan tanggal Hijriah. Koreksi menggeser tanggalnya saja, bukan nama harinya. */
    static String full(LocalDate day, Kalender k) {
        return full(day, k, DAYS, MONTHS);
    }

    static String full(LocalDate day, Kalender k, String[] hari, String[] bulan) {
        return hari[day.getDayOfWeek().getValue() - 1] + ", " + label(day, k, bulan);
    }

    static boolean isRamadan(LocalDate day, Kalender k) {
        return k.of(day)[1] == 9;
    }

    // Kalender pemerintah Indonesia dengan koreksi, dipakai bila lembaga tidak disebut.
    private static Kalender kemenag(int koreksi) {
        return Kalender.dasar("ID").geser(koreksi);
    }

    static Hitung terdekat(LocalDate today, int koreksi) { return terdekat(today, kemenag(koreksi)); }

    static int hariKeRamadan(LocalDate today, int koreksi) { return hariKeRamadan(today, kemenag(koreksi)); }

    static String label(LocalDate day, int koreksi) { return label(day, kemenag(koreksi)); }

    static String full(LocalDate day, int koreksi) { return full(day, kemenag(koreksi)); }

    static boolean isRamadan(LocalDate day, int koreksi) { return isRamadan(day, kemenag(koreksi)); }
}
