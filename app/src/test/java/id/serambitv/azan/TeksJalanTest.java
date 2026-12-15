package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TeksJalanTest {
    // Teks bergerak walau lebih pendek dari layar: masuk dari kanan, keluar di kiri, lalu berulang.
    @Test public void berjalanTerusMeskiTeksnyaPendek() {
        assertEquals(1000f, TeksJalan.posisi(0, 200, 1000, 100), 0.5f);
        assertEquals(900f, TeksJalan.posisi(1000, 200, 1000, 100), 0.5f);
        assertEquals(-199f, TeksJalan.posisi(11990, 200, 1000, 100), 0.5f);
        assertEquals(1000f, TeksJalan.posisi(12000, 200, 1000, 100), 0.5f);
    }
}
