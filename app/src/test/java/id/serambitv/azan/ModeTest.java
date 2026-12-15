package id.serambitv.azan;

import static org.junit.Assert.*;

import org.junit.Test;

public class ModeTest {
    @Test public void naikDariVersiLamaTetapMuslim() { assertEquals(Mode.MUSLIM, Mode.dari("", true)); }

    @Test public void pemasanganBaruLangsungUmum() { assertEquals(Mode.UMUM, Mode.dari("", false)); }

    @Test public void nilaiTakDikenalTidakCrash() { assertEquals(Mode.MUSLIM, Mode.dari("xyz", true)); }

    @Test public void pilihanTersimpanDipakai() { assertEquals(Mode.UMUM, Mode.dari("UMUM", true)); }

    @Test public void yangDitawarkan() {
        assertEquals(java.util.Arrays.asList(Mode.UMUM, Mode.MUSLIM, Mode.MASJID), Mode.ditawarkan());
    }

    @Test public void hanyaMuslimDanMasjidYangAzan() {
        assertFalse(Mode.UMUM.azan());
        assertTrue(Mode.MUSLIM.azan());
        assertTrue(Mode.MASJID.azan());
    }
}
