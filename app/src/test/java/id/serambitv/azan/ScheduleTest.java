package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.time.LocalDateTime;
import org.junit.Test;

public class ScheduleTest {
    // Jam contoh untuk tes, bukan jadwal resmi.
    static final Schedule S = Schedule.parse("2026-12-14,04:11,11:52,15:19,18:07,19:22");

    static LocalDateTime at(String t) { return LocalDateTime.parse("2026-12-14T" + t); }

    @Test public void dueAtExactTime() { assertEquals(Schedule.Prayer.DZUHUR, S.due(at("11:52:00"), "").prayer); }
    @Test public void keyNamesDateAndPrayer() { assertEquals("2026-12-14:DZUHUR", S.due(at("11:52:00"), "").key); }
    @Test public void notBefore() { assertNull(S.due(at("11:51:59"), "")); }
    @Test public void noLateAdhan() { assertNull(S.due(at("12:02:00"), "")); }
    @Test public void noRepeat() { assertNull(S.due(at("11:52:30"), "2026-12-14:DZUHUR")); }
    @Test public void brokenInput() { assertNull(Schedule.parse("abc\n\n2026-12-14,x").due(at("11:52:00"), "")); }
    @Test public void otherDay() { assertNull(S.due(LocalDateTime.parse("2026-12-15T11:52:00"), "")); }
}
