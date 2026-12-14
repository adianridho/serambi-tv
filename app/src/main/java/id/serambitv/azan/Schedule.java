package id.serambitv.azan;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

/** Jadwal salat dari CSV: tanggal,subuh,dzuhur,ashar,maghrib,isya. */
public final class Schedule {
    public enum Prayer { SUBUH, DZUHUR, ASHAR, MAGHRIB, ISYA }

    public static final class Due {
        public final Prayer prayer;
        public final String key;
        Due(Prayer prayer, String key) { this.prayer = prayer; this.key = key; }
    }

    private final Map<LocalDate, LocalTime[]> days = new HashMap<>();

    public static Schedule parse(String csv) {
        Schedule s = new Schedule();
        for (String line : csv.split("\n")) {
            String[] f = line.trim().split(",");
            if (f.length != 6) continue;
            try {
                LocalTime[] t = new LocalTime[5];
                for (int i = 0; i < 5; i++) t[i] = LocalTime.parse(f[i + 1].trim());
                s.days.put(LocalDate.parse(f[0].trim()), t);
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
