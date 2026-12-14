package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.time.LocalDate;
import org.junit.Test;

public class MomenTest {
    static LocalDate d(String s) { return LocalDate.parse(s); }

    // Tanggal dari Kalender Hijriah Indonesia terbitan Kemenag.
    @Test public void followsKemenagCalendar() {
        assertEquals("5 Rajab 1448 H", Hijri.label(d("2026-12-14"), 0));
        assertEquals("30 Ramadan 1448 H", Hijri.label(d("2027-03-09"), 0));
        assertEquals("1 Syawal 1448 H", Hijri.label(d("2027-03-10"), 0));
        assertEquals("1 Muharam 1449 H", Hijri.label(d("2027-06-06"), 0));
        assertEquals("21 Jumadilakhir 1448 H", Hijri.label(d("2026-12-01"), 0));
    }
    @Test public void nearestEventAndRamadan() {
        assertEquals("Isra Mikraj 22 hari lagi  \u00b7  Ramadan 56 hari lagi", Hijri.events(d("2026-12-14"), 0));
    }
    @Test public void eventDay() {
        assertEquals("Hari ini Isra Mikraj  \u00b7  Ramadan 34 hari lagi", Hijri.events(d("2027-01-05"), 0));
    }
    @Test public void duringRamadanNextIsNuzulul() {
        assertEquals("Nuzulul Quran 8 hari lagi", Hijri.events(d("2027-02-16"), 0));
    }
}