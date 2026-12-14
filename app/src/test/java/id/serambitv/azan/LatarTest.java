package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import org.junit.Test;

public class LatarTest {
    @Test public void umumTanpaFotoMasjid() {
        assertEquals(Arrays.asList("pemandangan", "album", "api", "air", "akuarium"), Latar.pilihan(Mode.UMUM));
    }

    @Test public void muslimAdaMasjid() {
        assertEquals(Arrays.asList("masjid", "pemandangan", "album", "api", "air", "akuarium"), Latar.pilihan(Mode.MUSLIM));
    }

    // Pilihan versi lama ("foto") atau yang tidak berlaku di mode ini jatuh ke pilihan pertama.
    @Test public void pilihanLamaDipetakan() {
        assertEquals("masjid", Latar.dari("foto", Mode.MUSLIM));
        assertEquals("pemandangan", Latar.dari("foto", Mode.UMUM));
        assertEquals("pemandangan", Latar.dari("masjid", Mode.UMUM));
        assertEquals("air", Latar.dari("air", Mode.UMUM));
    }

    @Test public void urutanSlide() {
        assertEquals(0, Latar.slide(29_999, 30, 3));
        assertEquals(1, Latar.slide(30_000, 30, 3));
        assertEquals(0, Latar.slide(90_000, 30, 3));
    }
}
