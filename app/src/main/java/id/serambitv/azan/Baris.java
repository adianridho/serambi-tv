package id.serambitv.azan;

import java.util.Arrays;
import java.util.List;

/** Baris layar pengaturan, urut seperti tampilnya. */
enum Baris {
    MODE, BAHASA, LOKASI, AZAN_SUBUH, AZAN_DZUHUR, AZAN_ASHAR, AZAN_MAGHRIB, AZAN_ISYA, VOLUME, PENGINGAT, TANDA, UCAPAN, HIJRIAH, LATAR, GANTI_FOTO, REMOTE;

    /** Belum memilih mode (null) tetap lengkap, agar kota bisa dipilih. */
    static List<Baris> untuk(Mode m) {
        return m == Mode.UMUM ? Arrays.asList(MODE, BAHASA, LATAR, GANTI_FOTO, REMOTE) : Arrays.asList(values());
    }

    /** Azan dan server remote HP sama-sama berjalan di layanan aksesibilitas. */
    static boolean perluLayanan(Mode m, boolean layananHidup, boolean remoteNyala) {
        return !layananHidup && (m != Mode.UMUM || remoteNyala);
    }

    static boolean bolehDialog(boolean selesai, boolean hancur) {
        return !selesai && !hancur;
    }

    static int geser(int posisi, int arah, int jumlah) {
        return Math.floorMod(posisi + arah, jumlah);
    }
}
