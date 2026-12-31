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

    private static final java.util.List<String> KOSONG = Collections.emptyList();

    @Test public void layarUtamaDiselingiKonten() {
        java.util.List<String> isi = Tayang.jabarkan(Tayang.semua(true, true, Collections.singletonList("p-1.jpg"), KOSONG),
                Collections.singletonList("p-1.jpg"), KOSONG, 1);
        assertEquals(Arrays.asList("utama", "kas", "utama", "infak", "utama", "poster:p-1.jpg", "utama", "kutipan:0"),
                Tayang.giliran(isi, true));
        assertEquals(isi, Tayang.giliran(isi, false));
        assertEquals(Collections.singletonList("utama"), Tayang.giliran(KOSONG, true));
    }

    @Test public void gantiSesuaiLamanya() {
        java.util.List<String> g = Arrays.asList("utama", "kas");
        assertEquals("utama", Tayang.layar(g, 20, 19));
        assertEquals("kas", Tayang.layar(g, 20, 20));
        assertEquals("utama", Tayang.layar(g, 20, 40));
        // Video tayang sampai habis, tidak ikut lama gambar.
        g = Arrays.asList("utama", "video:v-1-90.mp4");
        assertEquals("video:v-1-90.mp4", Tayang.layar(g, 20, 20));
        assertEquals("video:v-1-90.mp4", Tayang.layar(g, 20, 109));
        assertEquals("utama", Tayang.layar(g, 20, 110));
    }

    @Test public void berkasTerhapusDilewati() {
        assertEquals(Arrays.asList("kas", "kutipan:0", "kutipan:1"),
                Tayang.jabarkan(Arrays.asList("poster:p-9.jpg", "kas", "video:v-9-5.mp4", "kutipan"), KOSONG, KOSONG, 2));
    }

    @Test public void namaVideoDibatasi() {
        assertEquals(true, Tayang.namaVideo("v-1765766400000-95.mp4"));
        assertEquals(95, Tayang.detikVideo("v-1765766400000-95.mp4"));
        for (String jahat : new String[] { "../v-1-1.mp4", "v-1.mp4", "v-1-1.mp4/..", "v-1-999999.mp4", "" })
            assertEquals(jahat, false, Tayang.namaVideo(jahat));
        assertEquals(false, Tayang.namaIsi("video:../x"));
        assertEquals(false, Tayang.namaIsi("utama"));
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
