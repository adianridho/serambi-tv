package id.serambitv.azan;

import static org.junit.Assert.*;

import org.junit.Test;

public class ModeTest {
    @Test public void naikDariVersiLamaTetapMuslim() { assertEquals(Mode.MUSLIM, Mode.dari("", true)); }

    @Test public void pemasanganBaruBelumMemilih() { assertNull(Mode.dari("", false)); }

    @Test public void nilaiTakDikenalTidakCrash() { assertEquals(Mode.MUSLIM, Mode.dari("xyz", true)); }

    @Test public void pilihanTersimpanDipakai() { assertEquals(Mode.UMUM, Mode.dari("UMUM", true)); }

    // Masjid belum ditawarkan sampai layarnya dibuat.
    @Test public void yangDitawarkan() {
        assertEquals(java.util.Arrays.asList(Mode.UMUM, Mode.MUSLIM), Mode.ditawarkan());
    }

    @Test public void hanyaMuslimDanMasjidYangAzan() {
        assertFalse(Mode.UMUM.azan());
        assertTrue(Mode.MUSLIM.azan());
        assertTrue(Mode.MASJID.azan());
    }
}
