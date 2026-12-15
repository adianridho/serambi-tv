package id.serambitv.azan;

import java.time.LocalTime;

/** Letak matahari (terbit–tenggelam) atau bulan (tenggelam–terbit) pada garis beranda, 0 sampai 1. */
final class WaktuLangit {
    private static final int SEHARI = 24 * 3600;

    static boolean siang(LocalTime kini, LocalTime terbit, LocalTime tenggelam) {
        return !kini.isBefore(terbit) && kini.isBefore(tenggelam);
    }

    static float posisi(LocalTime kini, LocalTime terbit, LocalTime tenggelam) {
        boolean siang = siang(kini, terbit, tenggelam);
        int mulai = (siang ? terbit : tenggelam).toSecondOfDay();
        int akhir = (siang ? tenggelam : terbit).toSecondOfDay();
        return (float) Math.floorMod(kini.toSecondOfDay() - mulai, SEHARI) / Math.floorMod(akhir - mulai, SEHARI);
    }
}
