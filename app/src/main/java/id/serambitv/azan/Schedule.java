package id.serambitv.azan;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

/** Jadwal salat dari CSV: tanggal,subuh,dzuhur,ashar,maghrib,isya[,imsak,terbit,dhuha]. */
public final class Schedule {
    public enum Prayer { SUBUH, DZUHUR, ASHAR, MAGHRIB, ISYA }

    public static final class Due {
        public final Prayer prayer;
        public final String key;
        Due(Prayer prayer, String key) { this.prayer = prayer; this.key = key; }
    }

    private final Map<LocalDate, LocalTime[]> days = new HashMap<>();
    private final Map<LocalDate, LocalTime[]> extras = new HashMap<>();

    public static Schedule parse(String csv) {
        Schedule s = new Schedule();
        for (String line : csv.split("\n")) {
            String[] f = line.trim().split(",");
            if (f.length != 6 && f.length != 9) continue;
            try {
                LocalTime[] t = new LocalTime[5];
                for (int i = 0; i < 5; i++) t[i] = LocalTime.parse(f[i + 1].trim());
                LocalDate day = LocalDate.parse(f[0].trim());
                s.days.put(day, t);
                if (f.length == 9) {
                    LocalTime[] x = new LocalTime[3];
                    for (int i = 0; i < 3; i++) x[i] = LocalTime.parse(f[i + 6].trim());
                    s.extras.put(day, x);
                }
            } catch (java.time.format.DateTimeParseException ignored) {
                // baris rusak dilewati
            }
        }
        return s;
    }

    public static final class Next {
        public final Prayer prayer;
        public final LocalDateTime at;
        Next(Prayer prayer, LocalDateTime at) { this.prayer = prayer; this.at = at; }
    }

    /** Waktu salat hari itu, atau null bila belum terunduh. */
    public LocalTime[] times(LocalDate day) {
        return days.get(day);
    }

    /** Imsak, terbit, dan dhuha hari itu (bukan waktu azan), atau null. */
    public LocalTime[] extras(LocalDate day) {
        return extras.get(day);
    }

    /** Hitung mundur jam:menit:detik, dibulatkan ke atas. */
    static String hms(Duration left) {
        long s = Math.max(0, (left.toMillis() + 999) / 1000);
        return String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
    }

    /** Salat berikutnya, hari ini atau besok. */
    public Next next(LocalDateTime now) {
        for (int d = 0; d < 2; d++) {
            LocalDate day = now.toLocalDate().plusDays(d);
            LocalTime[] t = days.get(day);
            if (t == null) continue;
            for (Prayer p : Prayer.values()) {
                LocalDateTime at = day.atTime(t[p.ordinal()]);
                if (at.isAfter(now)) return new Next(p, at);
            }
        }
        return null;
    }

    static String countdown(Duration left) {
        long minutes = Math.max(1, (left.getSeconds() + 59) / 60);
        return (minutes >= 60 ? minutes / 60 + " jam " : "") + minutes % 60 + " menit";
    }

    /** Kunci imsak hari ini bila waktunya baru masuk dan belum diingatkan, atau null. */
    public String imsakDue(LocalDateTime now, String lastKey) {
        LocalTime[] x = extras.get(now.toLocalDate());
        if (x == null) return null;
        LocalDateTime at = now.toLocalDate().atTime(x[0]);
        if (now.isBefore(at) || Duration.between(at, now).getSeconds() >= 60) return null;
        String key = now.toLocalDate() + ":IMSAK";
        return key.equals(lastKey) ? null : key;
    }

    /** Salat yang waktunya baru masuk (kurang dari 60 detik) dan belum dipanggil. */
    public Due due(LocalDateTime now, String lastKey) {
        LocalTime[] t = days.get(now.toLocalDate());
        if (t == null) return null;
        for (Prayer p : Prayer.values()) {
            LocalDateTime at = now.toLocalDate().atTime(t[p.ordinal()]);
            long secs = Duration.between(at, now).getSeconds();
            if (now.isBefore(at) || secs >= 60) continue;
            String key = now.toLocalDate() + ":" + p;
            if (!key.equals(lastKey)) return new Due(p, key);
        }
        return null;
    }
}
