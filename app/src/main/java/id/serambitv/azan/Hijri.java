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

    /** { bulan, tanggal } Hijriah dari tiap momen. */
    private static final int[][] EVENT_DATES = { { 1, 1 }, { 1, 10 }, { 3, 12 }, { 7, 27 }, { 8, 15 }, { 9, 1 },
            { 9, 17 }, { 10, 1 }, { 12, 10 } };
    private static final String[] EVENT_NAMES = { "Tahun Baru Islam", "Asyura", "Maulid Nabi", "Isra Mikraj",
            "Nisfu Syakban", "Ramadan", "Nuzulul Quran", "Idulfitri", "Iduladha" };

    /** Momen Islam terdekat, ditambah Ramadan bila bukan itu yang terdekat. */
    static String events(LocalDate today, int correction) {
        boolean ramadanNow = isRamadan(today, correction);
        String nearest = null, ramadan = null;
        for (int n = 0; n < 400 && (nearest == null || ramadan == null); n++) {
            int[] h = of(today.plusDays(n + correction));
            for (int i = 0; i < EVENT_DATES.length; i++) {
                if (h[1] != EVENT_DATES[i][0] || h[2] != EVENT_DATES[i][1]) continue;
                String text = n == 0 ? "Hari ini " + EVENT_NAMES[i] : EVENT_NAMES[i] + " " + n + " hari lagi";
                if (nearest == null) nearest = text;
                if (ramadan == null && EVENT_NAMES[i].equals("Ramadan")) ramadan = text;
            }
        }
        if (nearest == null) return "";
        if (ramadanNow || ramadan == null || ramadan.equals(nearest)) return nearest;
        return nearest + "  \u00b7  " + ramadan;
    }

    static int saved(Context c) {
        return Updater.prefs(c).getInt("hijriah", 0);
    }

    static String label(LocalDate day, int correction) {
        int[] h = of(day.plusDays(correction));
        return h[2] + " " + MONTHS[h[1] - 1] + " " + h[0] + " H";
    }

    private static final String[] DAYS = { "Itsnain", "Tsulasa", "Arbiaa", "Khamis", "Jumat", "Sabtu", "Ahad" };

    /** Nama hari Islam dan tanggal Hijriah. Koreksi menggeser tanggalnya saja, bukan nama harinya. */
    static String full(LocalDate day, int correction) {
        return DAYS[day.getDayOfWeek().getValue() - 1] + ", " + label(day, correction);
    }

    static boolean isRamadan(LocalDate day, int correction) {
        return of(day.plusDays(correction))[1] == 9;
    }
}