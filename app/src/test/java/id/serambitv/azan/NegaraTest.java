package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.time.ZoneId;
import org.junit.Test;

public class NegaraTest {
    @Test public void bawaanDariZonaWaktu() {
        assertEquals(Negara.MY, Negara.dari("", "Asia/Kuala_Lumpur", false));
        assertEquals(Negara.SG, Negara.dari("", "Asia/Singapore", false));
        assertEquals(Negara.BN, Negara.dari("", "Asia/Brunei", false));
        assertEquals(Negara.ID, Negara.dari("", "Asia/Jakarta", false));
        // Pemasangan lama yang sudah punya kota Indonesia tidak berpindah negara.
        assertEquals(Negara.ID, Negara.dari("", "Asia/Singapore", true));
        assertEquals(Negara.BN, Negara.dari("BN", "Asia/Jakarta", true));
    }

    @Test public void zonaWaktu() {
        assertEquals(ZoneId.of("Asia/Makassar"), Negara.ID.zona("BALI"));
        assertEquals(ZoneId.of("Asia/Kuala_Lumpur"), Negara.MY.zona("BALI"));
        assertEquals(ZoneId.of("Asia/Brunei"), Negara.BN.zona(""));
    }

    @Test public void selisihBrunei() {
        assertEquals(0, Negara.selisihBrunei("Brunei-Muara"));
        assertEquals(1, Negara.selisihBrunei("Tutong"));
        assertEquals(3, Negara.selisihBrunei("Belait"));
        assertEquals(0, Negara.selisihBrunei("Temburong"));
    }
}
