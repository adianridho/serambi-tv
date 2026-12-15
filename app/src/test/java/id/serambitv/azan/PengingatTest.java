package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.time.LocalDateTime;
import org.junit.Test;

public class PengingatTest {
    private final Schedule s = Schedule.parse("2027-02-10,04:40,12:10,15:25,18:18,19:28,04:30,05:55,06:20\n");

    private static LocalDateTime jam(String t) { return LocalDateTime.parse("2027-02-10T" + t); }

    @Test public void kartuTampilPenuhTigaMenit() {
        assertEquals(3, Pengingat.BAWAAN);
        assertEquals("DZUHUR", Pengingat.aktif(s, jam("12:07:00"), 3, false).nama);
        // TV baru dinyalakan atau layanan baru hidup di tengah jendela: kartu tetap muncul.
        assertEquals("DZUHUR", Pengingat.aktif(s, jam("12:08:40"), 3, false).nama);
        assertEquals("DZUHUR", Pengingat.aktif(s, jam("12:09:59"), 3, false).nama);
    }

    @Test public void diLuarMenitnya() {
        assertNull(Pengingat.aktif(s, jam("12:06:59"), 3, false));
        assertNull(Pengingat.aktif(s, jam("12:10:00"), 3, false));
    }

    @Test public void dimatikan() { assertNull(Pengingat.aktif(s, jam("12:09:00"), 0, false)); }

    @Test public void imsakHanyaSaatRamadan() {
        assertNull(Pengingat.aktif(s, jam("04:28:00"), 3, false));
        assertEquals("IMSAK", Pengingat.aktif(s, jam("04:28:00"), 3, true).nama);
    }

    @Test public void jadwalKosong() { assertNull(Pengingat.aktif(Schedule.parse(""), jam("12:09:00"), 3, false)); }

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
