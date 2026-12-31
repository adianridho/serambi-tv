package id.serambitv.azan;

import java.util.ArrayList;
import java.util.List;

/** Halaman pengaturan. Mode, bahasa, negara, dan kota tetap di halaman depan. */
enum Kelompok {
    AZAN, WAKTU, TAMPILAN, DATA, SISTEM;

    /** Halaman tempat baris ini berada, atau null bila di halaman depan. */
    static Kelompok dari(Baris b) {
        if (b == Baris.MODE || b == Baris.BAHASA || b == Baris.NEGARA || b == Baris.LOKASI) return null;
        if (b.compareTo(Baris.AZAN_SUBUH) >= 0 && b.compareTo(Baris.UCAPAN) <= 0) return AZAN;
        if (b.compareTo(Baris.MUNDUR_SUBUH) >= 0 && b.compareTo(Baris.JUMAT_MENIT) <= 0) return WAKTU;
        switch (b) {
            case TAMPIL_KAS: case TAMPIL_INFAK: case DATA_HP: return DATA;
            case BERANDA: case REMOTE: case PEMBARUAN: case PULIHKAN: return SISTEM;
            default: return TAMPILAN;
        }
    }

    /** Baris pada satu halaman; null berarti halaman depan. */
    static List<Baris> isi(List<Baris> semua, Kelompok k) {
        List<Baris> out = new ArrayList<>();
        for (Baris b : semua) if (dari(b) == k) out.add(b);
        return out;
    }

    /** Halaman yang punya isi. Daftar mode Umum pendek, jadi tidak dibagi. */
    static List<Kelompok> untuk(Mode m, List<Baris> semua) {
        List<Kelompok> out = new ArrayList<>();
        if (m != Mode.UMUM) for (Kelompok k : values()) if (!isi(semua, k).isEmpty()) out.add(k);
        return out;
    }
}
