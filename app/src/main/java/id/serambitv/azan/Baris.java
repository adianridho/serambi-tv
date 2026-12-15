package id.serambitv.azan;

import java.util.Arrays;
import java.util.List;

/** Baris layar pengaturan, urut seperti tampilnya. */
enum Baris {
    MODE, BAHASA, SAPAAN, NEGARA, LOKASI, AZAN_SUBUH, AZAN_DZUHUR, AZAN_ASHAR, AZAN_MAGHRIB, AZAN_ISYA, VOLUME, PENGINGAT, TANDA, UCAPAN,
    MUNDUR_SUBUH, IQOMAH_SUBUH, SALAT_SUBUH, MUNDUR_DZUHUR, IQOMAH_DZUHUR, SALAT_DZUHUR, MUNDUR_ASHAR, IQOMAH_ASHAR, SALAT_ASHAR,
    MUNDUR_MAGHRIB, IQOMAH_MAGHRIB, SALAT_MAGHRIB, MUNDUR_ISYA, IQOMAH_ISYA, SALAT_ISYA, JUMAT_MENIT, TATA_LETAK, TEMA,
    LEMBAGA, HIJRIAH, LATAR, GANTI_FOTO, SCREENSAVER,
    TAMPIL_KAS, TAMPIL_INFAK, DATA_HP, BERANDA, REMOTE, PEMBARUAN, PULIHKAN;

    /** Belum memilih mode (null) tetap lengkap, agar kota bisa dipilih. */
    static List<Baris> untuk(Mode m) {
        if (m == Mode.UMUM) return Arrays.asList(MODE, BAHASA, SAPAAN, LATAR, GANTI_FOTO, SCREENSAVER, BERANDA, REMOTE, PEMBARUAN, PULIHKAN);
        List<Baris> semua = new java.util.ArrayList<>(Arrays.asList(values()));
        if (m == Mode.MASJID) semua.remove(SAPAAN);
        else semua.removeIf(b -> b.compareTo(MUNDUR_SUBUH) >= 0 && b.compareTo(TEMA) <= 0
                || b == TAMPIL_KAS || b == TAMPIL_INFAK || b == DATA_HP);
        return semua;
    }

    /** Satu penetapan Hijriah per negara (Indonesia: Kemenag), jadi baris pilihan lembaga tidak tampil. */
    static List<Baris> untuk(Mode m, Negara n) {
        List<Baris> baris = new java.util.ArrayList<>(untuk(m));
        baris.remove(LEMBAGA); // pilihan lembaga dimatikan: Indonesia mengikuti Kemenag
        return baris;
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

    /** Waktu screensaver mulai: milidetik dari pengaturan TV, dibulatkan ke menit antara 1 dan 60. */
    static int menitDiam(int ms) {
        return Math.max(1, Math.min(60, Math.round(ms / 60000f)));
    }

    /** Angka bersatuan (menit, detik) naik turun satu per satu, lalu berputar di ujungnya. */
    static int langkah(int kini, int arah, int min, int max) {
        int nilai = Math.max(min, Math.min(max, kini));
        return min + geser(nilai - min, arah, max - min + 1);
    }
}
