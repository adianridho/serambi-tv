package id.serambitv.azan;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Apa yang ditayangkan TV masjid pada suatu saat: hitung mundur azan, iqomah, salat, atau khutbah. */
final class MasjidJadwal {
    enum Fase { BIASA, AZAN, IQOMAH, SALAT, JUMAT }

    /** Semua dalam menit. */
    static final class Atur {
        final int salat, jumat;
        // Urut Subuh sampai Isya.
        private final int[] azan, iqomah;

        Atur(int[] azan, int[] iqomah, int salat, int jumat) {
            this.azan = azan;
            this.iqomah = iqomah;
            this.salat = salat;
            this.jumat = jumat;
        }

        /** Sama untuk semua waktu, kecuali iqomah Maghrib. */
        Atur(int azan, int iqomah, int iqomahMaghrib, int salat, int jumat) {
            this(new int[] { azan, azan, azan, azan, azan },
                    new int[] { iqomah, iqomah, iqomah, iqomahMaghrib, iqomah }, salat, jumat);
        }

        int azan(Schedule.Prayer p) {
            return azan[p.ordinal()];
        }

        int iqomah(Schedule.Prayer p) {
            return iqomah[p.ordinal()];
        }
    }

    static final class Keadaan {
        final Fase fase;
        final Schedule.Prayer salat;
        /** Detik sampai fase ini selesai, dan panjang fase seluruhnya. */
        final long sisa, total;
        final LocalDateTime pada;

        Keadaan(Fase fase, Schedule.Prayer salat, long sisa, long total, LocalDateTime pada) {
            this.fase = fase;
            this.salat = salat;
            this.sisa = sisa;
            this.total = total;
            this.pada = pada;
        }
    }

    static Keadaan keadaan(Schedule s, LocalDateTime now, Atur a) {
        // Kemarin ikut diperiksa: salat Isya bisa melewati tengah malam.
        for (LocalDate hari : new LocalDate[] { now.toLocalDate().minusDays(1), now.toLocalDate(), now.toLocalDate().plusDays(1) }) {
            LocalTime[] t = s.times(hari);
            if (t == null) continue;
            for (Schedule.Prayer p : Schedule.Prayer.values()) {
                LocalDateTime pada = hari.atTime(t[p.ordinal()]);
                LocalDateTime mulai = pada.minusMinutes(a.azan(p));
                if (now.isBefore(mulai)) continue;
                if (now.isBefore(pada)) return fase(Fase.AZAN, p, now, pada, a.azan(p), pada);
                if (p == Schedule.Prayer.DZUHUR && hari.getDayOfWeek() == DayOfWeek.FRIDAY) {
                    LocalDateTime usai = pada.plusMinutes(a.jumat);
                    if (now.isBefore(usai)) return fase(Fase.JUMAT, p, now, usai, a.jumat, pada);
                    continue;
                }
                LocalDateTime iqomah = pada.plusMinutes(a.iqomah(p));
                if (now.isBefore(iqomah)) return fase(Fase.IQOMAH, p, now, iqomah, a.iqomah(p), pada);
                LocalDateTime usai = iqomah.plusMinutes(a.salat);
                if (now.isBefore(usai)) return fase(Fase.SALAT, p, now, usai, a.salat, pada);
            }
        }
        return new Keadaan(Fase.BIASA, null, 0, 0, null);
    }

    private static Keadaan fase(Fase f, Schedule.Prayer p, LocalDateTime now, LocalDateTime usai, int menit, LocalDateTime pada) {
        return new Keadaan(f, p, Duration.between(now, usai).getSeconds(), menit * 60L, pada);
    }

    /** Di luar waktu salat: 0 layar utama, 1 kas, 2 infak, bergantian tiap 20 detik. */
    static int layar(long detik, boolean kas, boolean infak) {
        int jumlah = 1 + (kas ? 1 : 0) + (infak ? 1 : 0);
        int i = (int) (detik / 20 % jumlah);
        if (i == 1 && !kas) return 2;
        return i;
    }
}
