package id.serambitv.azan;

import android.content.Context;

import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;

/**
 * Tanggal Hijriah menurut kalender Kemenag. Penetapan sidang isbat bisa menggeser
 * kalender itu, karena itu ada koreksi -2..+2 hari.
 */
final class Hijri {
    static final int[] CORRECTIONS = { -2, -1, 0, 1, 2 };
    private static final String[] MONTHS = { "Muharam", "Safar", "Rabiulawal", "Rabiulakhir", "Jumadilawal",
            "Jumadilakhir", "Rajab", "Syakban", "Ramadan", "Syawal", "Zulkaidah", "Zulhijah" };

    /**
     * Tanggal 1 tiap bulan menurut Kalender Hijriah Indonesia terbitan Kemenag, mulai
     * Jumadilakhir 1448 sampai Syakban 1449. Di luar rentang ini dipakai Umm al-Qura.
     */
    private static final String[] STARTS = {
            "2026-11-11", "2026-12-10", "2027-01-09", "2027-02-08", "2027-03-10", "2027-04-08", "2027-05-08",
            "2027-06-06", "2027-07-06", "2027-08-04", "2027-09-02", "2027-10-02", "2027-10-31", "2027-11-30",
            "2027-12-29" };
    private static final int FIRST_YEAR = 1448, FIRST_MONTH = 6;

    /** { tahun, bulan 1-12, tanggal } Hijriah. */
    private static int[] of(LocalDate day) {
        for (int i = STARTS.length - 1; i >= 0; i--) {
            long n = ChronoUnit.DAYS.between(LocalDate.parse(STARTS[i]), day);
            if (n < 0) continue;
            if (n >= 30) break;
            int months = FIRST_MONTH - 1 + i;
            return new int[] { FIRST_YEAR + months / 12, months % 12 + 1, (int) n + 1 };
        }
        HijrahDate h = HijrahDate.from(day);
        return new int[] { h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.DAY_OF_MONTH) };
    }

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
    static Hitung terdekat(LocalDate today, int correction) {
        for (int n = 0; n < 400; n++) {
            int[] h = of(today.plusDays(n + correction));
            for (Momen m : Momen.values()) if (h[1] == m.bulan && h[2] == m.tanggal) return new Hitung(m, n);
        }
        return null;
    }

    /** Hari menuju 1 Ramadan, atau -1 selama Ramadan. */
    static int hariKeRamadan(LocalDate today, int correction) {
        if (isRamadan(today, correction)) return -1;
        for (int n = 1; n < 400; n++) {
            int[] h = of(today.plusDays(n + correction));
            if (h[1] == 9) return n;
        }
        return -1;
    }

    static int saved(Context c) {
        return Updater.prefs(c).getInt("hijriah", 0);
    }

    static String label(LocalDate day, int correction) {
        return label(day, correction, MONTHS);
    }

    static String label(LocalDate day, int correction, String[] bulan) {
        int[] h = of(day.plusDays(correction));
        return h[2] + " " + bulan[h[1] - 1] + " " + h[0] + " H";
    }

    private static final String[] DAYS = { "Itsnain", "Tsulasa", "Arbiaa", "Khamis", "Jumat", "Sabtu", "Ahad" };

    /** Nama hari Islam dan tanggal Hijriah. Koreksi menggeser tanggalnya saja, bukan nama harinya. */
    static String full(LocalDate day, int correction) {
        return full(day, correction, DAYS, MONTHS);
    }

    static String full(LocalDate day, int correction, String[] hari, String[] bulan) {
        return hari[day.getDayOfWeek().getValue() - 1] + ", " + label(day, correction, bulan);
    }

    static boolean isRamadan(LocalDate day, int correction) {
        return of(day.plusDays(correction))[1] == 9;
    }
}