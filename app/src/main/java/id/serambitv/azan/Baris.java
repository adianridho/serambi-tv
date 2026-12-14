package id.serambitv.azan;

import java.util.Arrays;
import java.util.List;

/** Baris layar pengaturan, urut seperti tampilnya. */
enum Baris {
    MODE, BAHASA, NEGARA, LOKASI, AZAN_SUBUH, AZAN_DZUHUR, AZAN_ASHAR, AZAN_MAGHRIB, AZAN_ISYA, VOLUME, PENGINGAT, TANDA, UCAPAN,
    HITUNG_AZAN, IQOMAH, IQOMAH_MAGHRIB, SALAT_MENIT, JUMAT_MENIT, HIJRIAH, LATAR, GANTI_FOTO,
    TAMPIL_KAS, TAMPIL_INFAK, DATA_HP, REMOTE, PEMBARUAN, PULIHKAN;

    /** Belum memilih mode (null) tetap lengkap, agar kota bisa dipilih. */
    static List<Baris> untuk(Mode m) {
        if (m == Mode.UMUM) return Arrays.asList(MODE, BAHASA, LATAR, GANTI_FOTO, REMOTE, PEMBARUAN, PULIHKAN);
        List<Baris> semua = new java.util.ArrayList<>(Arrays.asList(values()));
        if (m != Mode.MASJID) semua.removeAll(Arrays.asList(HITUNG_AZAN, IQOMAH, IQOMAH_MAGHRIB, SALAT_MENIT, JUMAT_MENIT,
                TAMPIL_KAS, TAMPIL_INFAK, DATA_HP));
        return semua;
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
