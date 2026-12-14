package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.time.Duration;
import java.time.LocalDateTime;
import org.junit.Test;

public class NextTest {
    static final Schedule S = Schedule.parse(
            "2026-12-14,04:10,11:51,15:17,18:05,19:20\n2026-12-15,04:11,11:52,15:18,18:06,19:21");

    static LocalDateTime at(String t) { return LocalDateTime.parse(t); }

    @Test public void laterToday() { assertEquals(Schedule.Prayer.DZUHUR, S.next(at("2026-12-14T08:00:00")).prayer); }
    @Test public void exactTimeMovesOn() { assertEquals(Schedule.Prayer.ASHAR, S.next(at("2026-12-14T11:51:00")).prayer); }
    @Test public void afterIsyaIsTomorrowSubuh() {
        assertEquals(at("2026-12-15T04:11:00"), S.next(at("2026-12-14T20:00:00")).at);
    }
    @Test public void noDataNoNext() { assertNull(S.next(at("2026-12-20T08:00:00"))); }
    @Test public void countdownRoundsUp() {
        assertEquals("3 jam 31 menit", Schedule.countdown(Duration.ofSeconds(3 * 3600 + 30 * 60 + 1)));
        assertEquals("12 menit", Schedule.countdown(Duration.ofMinutes(12)));
        assertEquals("1 menit", Schedule.countdown(Duration.ofSeconds(5)));
    }
}
