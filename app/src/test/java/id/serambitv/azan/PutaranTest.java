package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class PutaranTest {
    private static final String A = "video:v-1-60.mp4", B = "video:v-2-90.mp4";
    private final List<String> daftar = Arrays.asList(A, "kas", B);
    private final Putaran p = new Putaran();

    /** Dipanggil tiap detik seperti di TV. */
    private String jalan(List<String> d, long dari, long sampai) {
        String s = "";
        for (long t = dari; t <= sampai; t++) s = p.layar(d, 20, t);
        return s;
    }

    @Test public void mulaiDariYangPertamaSampaiHabis() {
        assertEquals(A, jalan(daftar, 1000, 1059));
        assertEquals("kas", jalan(daftar, 1060, 1079));
        assertEquals(B, jalan(daftar, 1080, 1169));
        assertEquals(A, jalan(daftar, 1170, 1170));
    }

    // Azan memotong surah: sesudahnya surah itu diulang dari awal, bukan kembali ke awal daftar.
    @Test public void setelahTerhentiMengulangYangTerpotong() {
        jalan(daftar, 1000, 1120);
        assertEquals(B, p.layar(daftar, 20, 3000));
        assertEquals(0, p.berjalan(3000));
        assertEquals(B, jalan(daftar, 3001, 3089));
        assertEquals(A, p.layar(daftar, 20, 3090));
    }

    @Test public void daftarDiubahTidakMengulangYangSedangTayang() {
        jalan(daftar, 1000, 1100);
        List<String> baru = Arrays.asList("infak", B, A);
        assertEquals(B, p.layar(baru, 20, 1101));
        assertEquals(21, p.berjalan(1101));
        // Yang sedang tayang dihapus: mulai lagi dari atas.
        assertEquals("kas", p.layar(Arrays.asList("kas", A), 20, 1102));
        assertEquals(0, p.berjalan(1102));
    }

    @Test public void jamTvMundurTidakMacet() {
        jalan(daftar, 5000, 5010);
        assertEquals(A, p.layar(daftar, 20, 10));
        assertEquals(0, p.berjalan(10));
    }
}
