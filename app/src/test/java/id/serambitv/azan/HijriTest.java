package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.Test;

public class HijriTest {
    // Kalender Umm al-Qura: 1 Ramadan 1448 jatuh pada 8 Februari 2027.
    static final LocalDate FIRST = LocalDate.parse("2027-02-08");

    @Test public void formatsIndonesianMonth() { assertEquals("1 Ramadan 1448 H", Hijri.label(FIRST, 0)); }
    @Test public void correctionShiftsDays() {
        assertEquals("2 Ramadan 1448 H", Hijri.label(FIRST, 1));
        assertFalse(Hijri.isRamadan(FIRST, -1));
    }
    @Test public void ramadan() {
        assertTrue(Hijri.isRamadan(FIRST, 0));
        assertFalse(Hijri.isRamadan(FIRST.minusDays(1), 0));
    }
    @Test public void imsakDueOnce() {
        Schedule s = Schedule.parse("2027-02-08,04:35,12:09,15:25,18:18,19:29,04:25,05:54,06:20");
        LocalDateTime at = FIRST.atTime(4, 25, 10);
        assertEquals("2027-02-08:IMSAK", s.imsakDue(at, ""));
        assertEquals(null, s.imsakDue(at, "2027-02-08:IMSAK"));
        assertEquals(null, s.imsakDue(FIRST.atTime(4, 26, 1), ""));
    }
}