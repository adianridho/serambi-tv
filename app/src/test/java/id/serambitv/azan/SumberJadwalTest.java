package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class SumberJadwalTest {
    @Test public void jakim() throws Exception {
        String json = "{\"prayerTime\":[{\"date\":\"01-Ogo-2026\",\"imsak\":\"05:56:00\",\"fajr\":\"06:06:00\","
                + "\"syuruk\":\"07:18:00\",\"dhuha\":\"07:43:00\",\"dhuhr\":\"13:19:00\",\"asr\":\"16:42:00\","
                + "\"maghrib\":\"19:17:00\",\"isha\":\"20:31:00\"}]}";
        assertEquals(Arrays.asList("2026-08-01,06:06,13:19,16:42,19:17,20:31,05:56,07:18,07:43"), SumberJadwal.jakim(json));
    }

    // Tahun yang belum terbit: balasan JAKIM berupa objek, bukan daftar.
    @Test public void jakimBelumTerbit() throws Exception {
        assertEquals(0, SumberJadwal.jakim("{\"prayerTime\":{\"data\":[\"No data\"]},\"status\":\"NO_RECORD!\"}").size());
    }

    @Test public void muisTanpaImsak() throws Exception {
        String json = "{\"result\":{\"records\":[{\"Date\":\"2026-12-31\",\"Subuh\":\"05:44\",\"Syuruk\":\"07:07\","
                + "\"Zohor\":\"13:10\",\"Asar\":\"16:34\",\"Maghrib\":\"19:10\",\"Isyak\":\"20:25\"},"
                + "{\"Date\":\"2026-12-30\",\"Subuh\":\"5:43\",\"Syuruk\":\"7:07\",\"Zohor\":\"1:09\",\"Asar\":\"4:33\","
                + "\"Maghrib\":\"7:10\",\"Isyak\":\"8:24\"}]}}";
        assertEquals(Arrays.asList("2026-12-30,05:43,13:09,16:33,19:10,20:24", "2026-12-31,05:44,13:10,16:34,19:10,20:25"),
                SumberJadwal.muis(json));
    }

    private static String bn(String tgl, String zohor) {
        return "{\"date\":\"" + tgl + "\",\"imsak\":\"4.45\",\"suboh\":\"4.55\",\"syuruk\":\"6.19\",\"doha\":\"6.43\","
                + "\"zohor\":\"" + zohor + "\",\"asar\":\"3.37\",\"maghrib\":\"6.09\",\"isyak\":\"7.24\"}";
    }

    @Test public void bruneiJamSoreDanSelisihDaerah() throws Exception {
        String json = "{\"data\":[{\"date\":\"\",\"imsak\":\"\"}," + bn("2026-12-13", "12.15") + "]}";
        assertEquals(Arrays.asList("2026-12-13,04:55,12:15,15:37,18:09,19:24,04:45,06:19,06:43"), SumberJadwal.brunei(json, 0));
        assertEquals(Arrays.asList("2026-12-13,04:58,12:18,15:40,18:12,19:27,04:48,06:22,06:46"), SumberJadwal.brunei(json, 3));
    }

    @Test public void salahKetikDibetulkan() throws Exception {
        String json = "{\"data\":[" + bn("2026-12-13", "12.15") + "," + bn("2026-12-14", "12.06") + "," + bn("2026-12-15", "12.16") + "]}";
        List<String> hasil = SumberJadwal.betulkan(SumberJadwal.brunei(json, 0));
        assertEquals("12:16", hasil.get(1).split(",")[2]);
        assertEquals("12:15", hasil.get(0).split(",")[2]);
    }

    @Test public void urutanKacauDibuang() {
        assertEquals(0, SumberJadwal.betulkan(Arrays.asList("2026-12-13,04:55,12:15,11:00,18:09,19:24")).size());
    }
}
