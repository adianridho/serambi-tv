package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class KategoriTest {
    @Test public void paketDikenal() {
        assertTrue(Kategori.VIDEO.memuat("com.google.android.youtube.tv"));
        assertTrue(Kategori.FILM.memuat("com.netflix.ninja"));
        assertTrue(Kategori.MUSIK.memuat("com.spotify.tv.android"));
        assertTrue(Kategori.SIARAN.memuat("com.mitv.livetv"));
    }

    @Test public void aplikasiMemuatSemua() { assertTrue(Kategori.APLIKASI.memuat("apa.saja")); }

    @Test public void sapaanMenurutJam() {
        assertEquals(0, Kategori.waktu(5));
        assertEquals(1, Kategori.waktu(11));
        assertEquals(2, Kategori.waktu(15));
        assertEquals(3, Kategori.waktu(18));
        assertEquals(3, Kategori.waktu(2));
    }
}
