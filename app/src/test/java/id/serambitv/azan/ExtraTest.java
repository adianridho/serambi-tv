package id.serambitv.azan;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.junit.Test;

public class ExtraTest {
    static final Schedule S = Schedule.parse("2026-12-14,04:10,11:51,15:17,18:05,19:20,04:00,05:30,05:59");
    static final LocalDate DAY = LocalDate.parse("2026-12-14");

    @Test public void readsImsakTerbitDhuha() {
        assertArrayEquals(new LocalTime[] { LocalTime.of(4, 0), LocalTime.of(5, 30), LocalTime.of(5, 59) }, S.extras(DAY));
    }
    @Test public void oldRowStillWorksWithoutExtras() {
        Schedule old = Schedule.parse("2026-12-14,04:10,11:51,15:17,18:05,19:20");
        assertEquals(5, old.times(DAY).length);
        assertNull(old.extras(DAY));
    }
    @Test public void extrasAreNeverTheNextPrayer() {
        assertEquals(Schedule.Prayer.DZUHUR, S.next(LocalDateTime.parse("2026-12-14T05:00:00")).prayer);
    }
    @Test public void clockCountdown() {
        assertEquals("03:19:05", Schedule.hms(Duration.ofSeconds(3 * 3600 + 19 * 60 + 5)));
        assertEquals("00:00:01", Schedule.hms(Duration.ofMillis(200)));
    }
}