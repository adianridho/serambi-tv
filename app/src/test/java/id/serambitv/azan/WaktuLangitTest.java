package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalTime;
import org.junit.Test;

public class WaktuLangitTest {
    private static final LocalTime TERBIT = LocalTime.of(6, 0), TENGGELAM = LocalTime.of(18, 0);

    private static LocalTime jam(int j, int m) { return LocalTime.of(j, m); }

    @Test public void matahariDariTerbitSampaiTenggelam() {
        assertTrue(WaktuLangit.siang(jam(6, 0), TERBIT, TENGGELAM));
        assertFalse(WaktuLangit.siang(jam(18, 0), TERBIT, TENGGELAM));
        assertEquals(0f, WaktuLangit.posisi(jam(6, 0), TERBIT, TENGGELAM), 0.001f);
        assertEquals(0.5f, WaktuLangit.posisi(jam(12, 0), TERBIT, TENGGELAM), 0.001f);
    }

    @Test public void bulanMelewatiTengahMalam() {
        assertFalse(WaktuLangit.siang(jam(0, 0), TERBIT, TENGGELAM));
        assertEquals(0f, WaktuLangit.posisi(jam(18, 0), TERBIT, TENGGELAM), 0.001f);
        assertEquals(0.5f, WaktuLangit.posisi(jam(0, 0), TERBIT, TENGGELAM), 0.001f);
        assertEquals(0.75f, WaktuLangit.posisi(jam(3, 0), TERBIT, TENGGELAM), 0.001f);
    }
}
