package id.serambitv.azan;

import static org.junit.Assert.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class SumberHijriahTest {
    @Test public void jakimMembawaTanggalHijriah() throws Exception {
        String json = "{\"prayerTime\":[{\"hijri\":\"1448-07-05\",\"date\":\"15-Dis-2026\",\"imsak\":\"05:48:00\","
                + "\"fajr\":\"05:58:00\",\"syuruk\":\"07:09:00\",\"dhuha\":\"07:34:00\",\"dhuhr\":\"13:11:00\","
                + "\"asr\":\"16:34:00\",\"maghrib\":\"19:08:00\",\"isha\":\"20:23:00\"}]}";
        Map<LocalDate, int[]> h = new HashMap<>();
        SumberJadwal.jakim(json, h);
        assertArrayEquals(new int[] { 1448, 7, 5 }, h.get(LocalDate.parse("2026-12-15")));
    }

    @Test public void moraMembawaTanggalHijriah() throws Exception {
        String json = "{\"data\":[{\"date\":\"2026-12-15\",\"tarikh\":\"5 Rejab 1448 H\",\"imsak\":\"4.46\",\"suboh\":\"4.56\","
                + "\"syuruk\":\"6.20\",\"doha\":\"6.44\",\"zohor\":\"12.16\",\"asar\":\"3.38\",\"maghrib\":\"6.10\",\"isyak\":\"7.25\"}]}";
        Map<LocalDate, int[]> h = new HashMap<>();
        SumberJadwal.brunei(json, 0, h);
        assertArrayEquals(new int[] { 1448, 7, 5 }, h.get(LocalDate.parse("2026-12-15")));
    }

    @Test public void jadwalMuhammadiyah() throws Exception {
        String json = "{\"success\":true,\"data\":{\"schedules\":[{\"date\":\"2026-12-15\",\"hijri\":\"6 Rajab 1448 H\","
                + "\"imsak\":\"04:09\",\"subuh\":\"04:19\",\"terbit\":\"05:32\",\"dhuha\":\"05:59\",\"dzuhur\":\"11:50\","
                + "\"ashar\":\"15:17\",\"maghrib\":\"18:04\",\"isya\":\"19:20\"}]}}";
        List<String> baris = SumberJadwal.khgt(json);
        assertEquals("2026-12-15,04:19,11:50,15:17,18:04,19:20,04:09,05:32,05:59", baris.get(0));
    }

    @Test public void wilayahMuhammadiyahHarusDiIndonesia() throws Exception {
        String json = "{\"success\":true,\"data\":[{\"name\":\"Bogor, Georgia\",\"lat\":\"1\",\"lng\":\"2\"},"
                + "{\"name\":\"Bogor, West Java, Indonesia\",\"lat\":\"-6.5454\",\"lng\":\"107.0018\"}]}";
        assertArrayEquals(new double[] { -6.5454, 107.0018 }, SumberJadwal.titikKhgt(json), 1e-6);
    }

    @Test public void pengumumanDariRepo() {
        Pembaruan p = Pembaruan.baca("{\"bulan\":{\"ID\":{\"1448-09\":\"2027-02-09\",\"1448-10\":\"2027-05-01\",\"x\":\"y\"},"
                + "\"NU\":{\"1448-08\":\"2027-01-10\"}}}", "contoh/serambi-tv");
        assertEquals(LocalDate.parse("2027-02-09"), p.bulan("ID").get(Kalender.kunci(1448, 9)));
        // Meleset lebih dari 3 hari dari perkiraan: salah ketik, ditolak.
        assertNull(p.bulan("ID").get(Kalender.kunci(1448, 10)));
        assertEquals(1, p.bulan("ID").size());
        assertEquals(1, p.bulan("NU").size());
        assertTrue(p.bulan("MY").isEmpty());
    }
}
