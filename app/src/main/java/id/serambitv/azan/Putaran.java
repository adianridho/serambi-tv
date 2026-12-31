package id.serambitv.azan;

import java.util.Collections;
import java.util.List;

/**
 * Giliran tayang yang ingat posisinya. Setelah terhenti (azan, redup, atau di luar jadwal), konten yang
 * terpotong diputar lagi dari awal, jadi surah panjang tidak mulai di tengah dan daftar panjang berlanjut.
 */
final class Putaran {
    /** Selisih detik antarpanggilan yang dianggap terhenti. */
    private static final int JEDA = 3;

    private List<String> daftar = Collections.emptyList();
    private int ke;
    private long mulai, terakhir;

    String layar(List<String> baru, int lama, long detik) {
        String kini = daftar.isEmpty() ? null : daftar.get(ke);
        boolean terhenti = detik - terakhir > JEDA || detik < terakhir;
        terakhir = detik;
        if (!baru.equals(daftar)) {
            // Daftar diubah pengurus: konten yang sedang tayang tidak diulang bila masih ada.
            int letak = kini == null ? -1 : ke < baru.size() && kini.equals(baru.get(ke)) ? ke : baru.indexOf(kini);
            daftar = new java.util.ArrayList<>(baru);
            ke = Math.max(0, letak);
            if (letak < 0) mulai = detik;
        }
        if (terhenti) mulai = detik;
        while (detik - mulai >= Tayang.lama(daftar.get(ke), lama)) {
            mulai += Tayang.lama(daftar.get(ke), lama);
            ke = (ke + 1) % daftar.size();
        }
        return daftar.get(ke);
    }

    /** Sudah berapa detik konten ini tayang. */
    int berjalan(long detik) {
        return (int) Math.max(0, detik - mulai);
    }
}
