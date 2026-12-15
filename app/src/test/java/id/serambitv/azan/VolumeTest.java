package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class VolumeTest {
    @Test public void percentOfMax() {
        assertEquals(8, Volume.level(50, 15));
        assertEquals(25, Volume.level(25, 100));
        assertEquals(15, Volume.level(100, 15));
    }
    @Test public void naikTurunPerSatu() {
        assertEquals(1, Volume.geser(Volume.FOLLOW_TV, 1));
        assertEquals(51, Volume.geser(50, 1));
        assertEquals(49, Volume.geser(50, -1));
        assertEquals(Volume.FOLLOW_TV, Volume.geser(1, -1));
        assertEquals(Volume.FOLLOW_TV, Volume.geser(100, 1));
        assertEquals(100, Volume.geser(Volume.FOLLOW_TV, -1));
    }
    @Test public void neverSilentAndNeverOverMax() {
        assertEquals(1, Volume.level(1, 15));
        assertEquals(15, Volume.level(400, 15));
    }
}