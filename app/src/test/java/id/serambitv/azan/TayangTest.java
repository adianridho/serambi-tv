package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class TayangTest {
    private final Schedule s = Schedule.parse("2027-02-09,04:40,12:10,15:25,18:18,19:28\n"
            + "2027-02-10,04:40,12:10,15:25,18:18,19:28\n2027-02-11,04:40,12:10,15:25,18:18,19:28\n");

    private static LocalDateTime t(String jam) { return LocalDateTime.parse("2027-02-10T" + jam); }

    @Test public void layarUtamaDiselingiKonten() {
        assertEquals(Arrays.asList("utama", "kas", "utama", "infak", "utama", "poster:p-1.jpg", "utama", "kutipan:0"),
                Tayang.giliran(true, true, Collections.singletonList("p-1.jpg"), 1));
        assertEquals(Collections.singletonList("utama"), Tayang.giliran(false, false, Collections.<String>emptyList(), 0));
    }

    @Test public void gantiTiapDuaPuluhDetik() {
        java.util.List<String> g = Tayang.giliran(true, false, Collections.<String>emptyList(), 0);
        assertEquals("utama", Tayang.layar(g, 19));
        assertEquals("kas", Tayang.layar(g, 20));
        assertEquals("utama", Tayang.layar(g, 40));
    }

    // Jarak dihitung dari waktu azan: "Ashar +20 sampai Maghrib -5".
    @Test public void kontenHanyaDiLuarJarakAzan() {
        assertEquals(false, Tayang.boleh(s, t("15:44:59"), 5, 20));
        assertEquals(true, Tayang.boleh(s, t("15:45:00"), 5, 20));
        assertEquals(true, Tayang.boleh(s, t("18:13:00"), 5, 20));
        assertEquals(false, Tayang.boleh(s, t("18:13:01"), 5, 20));
        // Sebelum Subuh, acuannya Isya kemarin.
        assertEquals(true, Tayang.boleh(s, t("01:00:00"), 5, 20));
        assertEquals(true, Tayang.boleh(s, t("15:25:30"), 0, 0));
        assertEquals(true, Tayang.boleh(Schedule.parse(""), t("10:00:00"), 5, 20));
    }

    @Test public void redupDariIsyaSampaiSubuh() {
        // Mulai 60 menit sesudah Isya, selesai 30 menit sebelum Subuh.
        assertEquals(false, Tayang.redup(s, t("20:27:59"), 60, 30));
        assertEquals(true, Tayang.redup(s, t("20:28:00"), 60, 30));
        assertEquals(true, Tayang.redup(s, t("00:30:00"), 60, 30));
        assertEquals(true, Tayang.redup(s, t("04:09:59"), 60, 30));
        assertEquals(false, Tayang.redup(s, t("04:10:00"), 60, 30));
        assertEquals(false, Tayang.redup(s, t("12:00:00"), 60, 30));
        assertEquals(false, Tayang.redup(Schedule.parse(""), t("23:00:00"), 60, 30));
    }

    // Nama poster datang dari HP: tidak boleh keluar dari folder poster.
    @Test public void namaPosterDibatasi() {
        assertEquals(true, Tayang.namaPoster("p-1765766400000.jpg"));
        for (String jahat : new String[] { "../masjid.json", "p-1.jpg/..", "p-.jpg", "qris", "", "p-1.png" })
            assertEquals(jahat, false, Tayang.namaPoster(jahat));
    }

    @Test public void posterTerurutDariYangLama() {
        assertEquals(Arrays.asList("p-2.jpg", "p-10.jpg"),
                Tayang.urutPoster(new String[] { "p-10.jpg", "catatan.txt", "p-2.jpg" }));
        assertEquals(Collections.emptyList(), Tayang.urutPoster(null));
    }
}
