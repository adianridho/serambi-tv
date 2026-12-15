package id.serambitv.azan;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Pengingat beberapa menit sebelum salat, dan sebelum imsak saat Ramadan. */
final class Pengingat {
    /** Lama kartu pengingat tampil sebelum waktunya, dalam menit; 0 berarti padam. */
    static final int BAWAAN = 3, MAKS = 30;

    static final class Kejadian {
        final String nama;
        final LocalDateTime pada;
        Kejadian(String nama, LocalDateTime pada) { this.nama = nama; this.pada = pada; }
    }

    /** Menit yang tersisa sampai waktunya, dibulatkan ke atas; 0 bila sudah lewat. */
    static int menitTersisa(LocalDateTime pada, LocalDateTime now) {
        long detik = Duration.between(now, pada).getSeconds();
        return detik <= 0 ? 0 : (int) ((detik + 59) / 60);
    }

    /** Waktu yang kartunya harus tampil sekarang: sejak "menit" sebelumnya sampai tiba. */
    static Kejadian aktif(Schedule s, LocalDateTime now, int menit, boolean ramadan) {
        if (menit <= 0) return null;
        LocalTime[] t = s.times(now.toLocalDate()), x = s.extras(now.toLocalDate());
        if (ramadan && x != null) {
            Kejadian k = cek("IMSAK", now.toLocalDate().atTime(x[0]), now, menit);
            if (k != null) return k;
        }
        if (t == null) return null;
        for (Schedule.Prayer p : Schedule.Prayer.values()) {
            Kejadian k = cek(p.name(), now.toLocalDate().atTime(t[p.ordinal()]), now, menit);
            if (k != null) return k;
        }
        return null;
    }

    private static Kejadian cek(String nama, LocalDateTime pada, LocalDateTime now, int menit) {
        boolean tampil = !now.isBefore(pada.minusMinutes(menit)) && now.isBefore(pada);
        return tampil ? new Kejadian(nama, pada) : null;
    }
}
