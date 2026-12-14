package id.serambitv.azan;

import android.content.Context;

import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;

/**
 * Tanggal Hijriah menurut kalender Umm al-Qura. Penetapan pemerintah (sidang isbat)
 * bisa berbeda sehari, karena itu ada koreksi -2..+2 hari.
 */
final class Hijri {
    static final int[] CORRECTIONS = { -2, -1, 0, 1, 2 };
    private static final String[] MONTHS = { "Muharam", "Safar", "Rabiulawal", "Rabiulakhir", "Jumadilawal",
            "Jumadilakhir", "Rajab", "Syakban", "Ramadan", "Syawal", "Zulkaidah", "Zulhijah" };

    static int saved(Context c) {
        return Updater.prefs(c).getInt("hijriah", 0);
    }

    static String label(LocalDate day, int correction) {
        HijrahDate h = HijrahDate.from(day.plusDays(correction));
        return h.get(ChronoField.DAY_OF_MONTH) + " " + MONTHS[h.get(ChronoField.MONTH_OF_YEAR) - 1]
                + " " + h.get(ChronoField.YEAR) + " H";
    }

    private static final String[] DAYS = { "Itsnain", "Tsulasa", "Arbiaa", "Khamis", "Jumat", "Sabtu", "Ahad" };

    /** Nama hari Islam dan tanggal Hijriah. Koreksi menggeser tanggalnya saja, bukan nama harinya. */
    static String full(LocalDate day, int correction) {
        return DAYS[day.getDayOfWeek().getValue() - 1] + ", " + label(day, correction);
    }

    static boolean isRamadan(LocalDate day, int correction) {
        return HijrahDate.from(day.plusDays(correction)).get(ChronoField.MONTH_OF_YEAR) == 9;
    }
}