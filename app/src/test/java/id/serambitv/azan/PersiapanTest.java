package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PersiapanTest {
    @Test public void langkahDibatasi() {
        assertEquals(1, Persiapan.langkah(0));
        assertEquals(3, Persiapan.langkah(3));
        assertEquals(4, Persiapan.langkah(9));
    }

    @Test public void sebelumnyaSudahSekarangBerkedip() {
        assertEquals(Persiapan.Status.SUDAH, Persiapan.status(0, 2));
        assertEquals(Persiapan.Status.KINI, Persiapan.status(1, 2));
        assertEquals(Persiapan.Status.BELUM, Persiapan.status(2, 2));
    }

    @Test public void langkahTerakhirSemuaSudah() {
        for (int i = 0; i < Persiapan.JUMLAH; i++) assertEquals(Persiapan.Status.SUDAH, Persiapan.status(i, 4));
    }

    // Gerak mengikuti mockup: atap turun 1 detik setelah jeda 0,7 detik.
    @Test public void kemajuanAnimasi() {
        assertEquals(0f, Persiapan.maju(0.5f, 0.7f, 1f), 0.001f);
        assertEquals(0.5f, Persiapan.maju(1.2f, 0.7f, 1f), 0.001f);
        assertEquals(1f, Persiapan.maju(5f, 0.7f, 1f), 0.001f);
    }
}
