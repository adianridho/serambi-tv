package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import org.junit.Test;

public class DokTest {
    // Aplikasi tontonan di depan, lalu Serambi TV; sisanya menurut nama.
    @Test public void urutanDeretan() {
        assertEquals(Arrays.asList("com.google.android.youtube.tv", "com.netflix.ninja", "com.amazon.amazonvideo.livingroom",
                        "com.vidio.android.tv", "id.serambitv.azan", "apel", "com.google.android.youtube.tvmusic", "zebra"),
                Dok.urut(Arrays.asList(
                        new String[] { "zebra", "Zebra" },
                        new String[] { "com.vidio.android.tv", "Vidio" },
                        new String[] { "com.google.android.youtube.tvmusic", "YouTube Music" },
                        new String[] { "com.netflix.ninja", "Netflix" },
                        new String[] { "apel", "apel" },
                        new String[] { "id.serambitv.azan", "Serambi TV" },
                        new String[] { "com.amazon.amazonvideo.livingroom", "Prime Video" },
                        new String[] { "com.google.android.youtube.tv", "YouTube" })));
    }

    @Test public void sapaanBuatanSendiri() {
        assertEquals("Selamat pagi Jakarta", Dok.sapaan("  Jakarta  ", "Selamat pagi"));
        assertEquals("Good evening Team", Dok.sapaan("Team", "Good evening"));
        assertEquals("Selamat pagi", Dok.sapaan("   ", "Selamat pagi"));
        assertEquals("Selamat pagi", Dok.sapaan(null, "Selamat pagi"));
    }

    @Test public void sapaanMenurutJam() {
        assertEquals(0, Dok.waktu(5));
        assertEquals(1, Dok.waktu(11));
        assertEquals(2, Dok.waktu(15));
        assertEquals(3, Dok.waktu(18));
        assertEquals(3, Dok.waktu(2));
    }
}
