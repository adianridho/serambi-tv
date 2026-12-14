package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import org.junit.Test;

public class BarisTest {
    @Test public void umumTanpaBarisIbadah() {
        assertEquals(Arrays.asList(Baris.MODE, Baris.BAHASA, Baris.LATAR, Baris.REMOTE), Baris.untuk(Mode.UMUM));
    }

    @Test public void muslimLengkap() { assertEquals(12, Baris.untuk(Mode.MUSLIM).size()); }

    // Pemasangan baru harus bisa memilih kota.
    @Test public void belumMemilihModeTetapBisaPilihKota() { assertEquals(12, Baris.untuk(null).size()); }

    @Test public void geserMelingkar() {
        assertEquals(3, Baris.geser(0, -1, 4));
        assertEquals(0, Baris.geser(3, 1, 4));
    }
}
