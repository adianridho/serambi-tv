package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Arrays;
import org.junit.Test;

public class BerkasProviderTest {
    private static String t(String... s) {
        return BerkasProvider.tujuan(Arrays.asList(s));
    }

    @Test public void hanyaRekamanDanCatatan() {
        assertEquals("adzan/azan-1.mp3", t("adzan", "azan-1.mp3"));
        assertEquals("adzan/subuh/Azan Subuh.MP3", t("adzan", "subuh", "Azan Subuh.MP3"));
        assertEquals("pulihkan.txt", t("pulihkan.txt"));
    }

    @Test public void tujuanLainDitolak() {
        assertNull(t());
        assertNull(t("masjid.json"));
        assertNull(t("adzan", "a.txt"));
        assertNull(t("adzan", ".mp3"));
        assertNull(t("adzan", "..", "a.mp3"));
        assertNull(t("adzan", "../../x.mp3"));
        assertNull(t("adzan", "subuh", "..\\x.mp3"));
        assertNull(t("video", "a.mp3"));
    }
}
