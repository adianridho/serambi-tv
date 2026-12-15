package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.time.LocalDateTime;
import org.junit.Test;

public class PengingatTest {
    private final Schedule s = Schedule.parse("2027-02-10,04:40,12:10,15:25,18:18,19:28,04:30,05:55,06:20\n");

    private static LocalDateTime jam(String t) { return LocalDateTime.parse("2027-02-10T" + t); }

    @Test public void limaMenitSebelumSalat() {
        Pengingat.Kejadian k = Pengingat.due(s, jam("12:05:00"), 5, false, "");
        assertEquals("DZUHUR", k.nama);
        assertEquals("2027-02-10:REM:DZUHUR", k.kunci);
    }

    @Test public void tidakDiulang() { assertNull(Pengingat.due(s, jam("12:05:30"), 5, false, "2027-02-10:REM:DZUHUR")); }

    @Test public void diLuarMenitnya() {
        assertNull(Pengingat.due(s, jam("12:04:59"), 5, false, ""));
        assertNull(Pengingat.due(s, jam("12:06:00"), 5, false, ""));
    }

    @Test public void dimatikan() { assertNull(Pengingat.due(s, jam("12:05:00"), 0, false, "")); }

    @Test public void imsakHanyaSaatRamadan() {
        assertNull(Pengingat.due(s, jam("04:25:00"), 5, false, ""));
        assertEquals("IMSAK", Pengingat.due(s, jam("04:25:00"), 5, true, "").nama);
    }

    @Test public void jadwalKosong() { assertNull(Pengingat.due(Schedule.parse(""), jam("12:05:00"), 5, false, "")); }

    // Kartu pengingat tetap tampil sampai azan; angkanya ikut berkurang.
    @Test public void sisaMenitSampaiAzan() {
        assertEquals(5, Pengingat.menitTersisa(jam("12:10:00"), jam("12:05:00")));
        assertEquals(5, Pengingat.menitTersisa(jam("12:10:00"), jam("12:05:59")));
        assertEquals(4, Pengingat.menitTersisa(jam("12:10:00"), jam("12:06:00")));
        assertEquals(1, Pengingat.menitTersisa(jam("12:10:00"), jam("12:09:59")));
        assertEquals(0, Pengingat.menitTersisa(jam("12:10:00"), jam("12:10:00")));
        assertEquals(0, Pengingat.menitTersisa(jam("12:10:00"), jam("12:11:00")));
    }
}
