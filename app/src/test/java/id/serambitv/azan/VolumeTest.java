package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class VolumeTest {
    @Test public void percentOfMax() {
        assertEquals(8, Volume.level(50, 15));
        assertEquals(25, Volume.level(25, 100));
        assertEquals(15, Volume.level(100, 15));
    }
    @Test public void neverSilentAndNeverOverMax() {
        assertEquals(1, Volume.level(1, 15));
        assertEquals(15, Volume.level(400, 15));
    }
}