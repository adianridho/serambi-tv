package id.serambitv.azan;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Pengingat beberapa menit sebelum salat, dan sebelum imsak saat Ramadan. */
final class Pengingat {
    static final int[] MENIT = { 0, 5, 10, 15 };

    static final class Kejadian {
        final String nama, kunci;
        final LocalDateTime pada;
        Kejadian(String nama, String kunci, LocalDateTime pada) { this.nama = nama; this.kunci = kunci; this.pada = pada; }
    }

    /** Menit yang tersisa sampai waktunya, dibulatkan ke atas; 0 bila sudah lewat. */
    static int menitTersisa(LocalDateTime pada, LocalDateTime now) {
        long detik = Duration.between(now, pada).getSeconds();
        return detik <= 0 ? 0 : (int) ((detik + 59) / 60);
    }

    static Kejadian due(Schedule s, LocalDateTime now, int menit, boolean ramadan, String lastKey) {
        if (menit <= 0) return null;
        LocalTime[] t = s.times(now.toLocalDate()), x = s.extras(now.toLocalDate());
        if (ramadan && x != null) {
            Kejadian k = cek("IMSAK", now.toLocalDate().atTime(x[0]), now, menit, lastKey);
            if (k != null) return k;
        }
        if (t == null) return null;
        for (Schedule.Prayer p : Schedule.Prayer.values()) {
            Kejadian k = cek(p.name(), now.toLocalDate().atTime(t[p.ordinal()]), now, menit, lastKey);
            if (k != null) return k;
        }
        return null;
    }

    private static Kejadian cek(String nama, LocalDateTime pada, LocalDateTime now, int menit, String lastKey) {
        LocalDateTime mulai = pada.minusMinutes(menit);
        if (now.isBefore(mulai) || Duration.between(mulai, now).getSeconds() >= 60) return null;
        String kunci = now.toLocalDate() + ":REM:" + nama;
        return kunci.equals(lastKey) ? null : new Kejadian(nama, kunci, pada);
    }
}
