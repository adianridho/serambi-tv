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
