package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class PembaruanTest {
    private static final String REPO = "contoh/serambi-tv";
    private static final String SHA = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    private static String json(String apk, String sha) {
        return "{\"versiKode\":3,\"versiNama\":\"1.1\",\"apk\":\"" + apk + "\",\"sha256\":\"" + sha + "\","
                + "\"hijriah\":{\"MY\":-1},\"jadwal\":{\"SG|Singapura\":[\"2027-01-01,05:44,13:10,16:34,19:10,20:25\","
                + "\"2027-01-02,05:44,13:10,12:00,19:10,20:25\",\"rusak\"]}}";
    }

    private static final String APK = "https://github.com/" + REPO + "/releases/download/v1.1/serambi-tv.apk";

    @Test public void dibaca() {
        Pembaruan p = Pembaruan.baca(json(APK, SHA), REPO);
        assertEquals(3, p.versiKode);
        assertEquals(APK, p.apk);
        assertEquals(Integer.valueOf(-1), p.hijriah.get("MY"));
        // Baris kacau dibuang.
        assertEquals(1, p.jadwal("SG|Singapura").size());
        assertEquals(0, p.jadwal("MY|WLY01").size());
    }

    @Test public void apkDariTempatLainAtauTanpaSidikDiabaikan() {
        assertNull(Pembaruan.baca(json("https://contoh.com/x.apk", SHA), REPO).apk);
        assertNull(Pembaruan.baca(json("http://github.com/" + REPO + "/releases/download/v1/x.apk", SHA), REPO).apk);
        assertNull(Pembaruan.baca(json("https://github.com/lain/repo/releases/download/v1/x.apk", SHA), REPO).apk);
        assertNull(Pembaruan.baca(json(APK, "abc"), REPO).apk);
    }

    @Test public void rusakDiabaikan() {
        assertNull(Pembaruan.baca("<html>", REPO));
    }

    @Test public void sidik() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Pembaruan.sha256("abc".getBytes()));
    }

    @Test public void statusPemasanganBolehDiisiSistemSejakAndroid12() {
        // Tanpa FLAG_MUTABLE, getBroadcast melempar di Android 12+ dan aplikasi jatuh.
        assertEquals(android.app.PendingIntent.FLAG_UPDATE_CURRENT, Pasang.bendera(30));
        assertEquals(android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_MUTABLE, Pasang.bendera(31));
    }
}
