package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import org.junit.Test;

public class KutipanBawaanTest {
    private static final String CONTOH = "{\"id\":[{\"sumber\":\"A\",\"isi\":\"satu\"},{\"sumber\":\"B\",\"isi\":\"dua\"}],\"en\":[{\"sumber\":\"C\",\"isi\":\"three\"}]}";

    @Test public void dibacaMenurutBahasa() {
        assertEquals("satu", KutipanBawaan.baca(CONTOH, "id").get(0).isi);
        assertEquals("three", KutipanBawaan.baca(CONTOH, "en").get(0).isi);
        assertEquals("three", KutipanBawaan.baca(CONTOH, "xx").get(0).isi);
        assertEquals(0, KutipanBawaan.baca("rusak", "id").size());
    }

    // Satu kutipan bawaan per giliran, supaya poster dan isian pengurus tidak tenggelam.
    @Test public void satuBawaanBergantianSetelahIsianPengurus() {
        MasjidData d = MasjidData.baca("{\"kutipan\":[{\"sumber\":\"P\",\"isi\":\"punya pengurus\"}]}");
        List<MasjidData.Kutipan> b = KutipanBawaan.baca(CONTOH, "id");
        assertEquals(2, d.kutipanTayang(b, 0).size());
        assertEquals("satu", d.kutipanTayang(b, 59).get(1).isi);
        assertEquals("dua", d.kutipanTayang(b, 60).get(1).isi);
        assertEquals("satu", d.kutipanTayang(b, 120).get(1).isi);
    }

    @Test public void bawaanBisaDimatikanDanTersimpan() {
        assertTrue(MasjidData.baca("{}").bawaan);
        MasjidData d = MasjidData.baca("{\"bawaan\":false}");
        assertEquals(0, d.kutipanTayang(KutipanBawaan.baca(CONTOH, "id"), 0).size());
        assertEquals(false, MasjidData.baca(d.json()).bawaan);
    }

    @Test public void berkasBawaanLengkapDanBersumber() throws Exception {
        String json = new String(Files.readAllBytes(Paths.get("src/main/assets/kutipan.json")), StandardCharsets.UTF_8);
        for (String kode : new String[] { "id", "ms", "en" }) {
            List<MasjidData.Kutipan> k = KutipanBawaan.baca(json, kode);
            assertTrue(kode, k.size() >= 7);
            for (MasjidData.Kutipan q : k) {
                // Syarat IslamHouse: ayat memuat nama terjemahan, versi, dan sumber; hadis memuat sumber.
                assertTrue(q.sumber, q.sumber.matches(".+ · (Terjemahan Kemenag|Rowwad Translation Center) v[\\d.]+ · (Sumber|Source): QuranEnc\\.com"
                        + "|.+ · (Sumber|Source): HadeethEnc\\.com #\\d+"));
                assertTrue(q.sumber, q.isi.length() > 20 && q.isi.length() <= 400);
                assertTrue(q.sumber, !q.isi.matches("(?s).*\\[\\d+].*"));
            }
        }
    }

    // Gelar berbahasa Arab tidak boleh terpotong ke baris berikutnya di tengah frasa.
    @Test public void frasaArabTidakTerpotong() {
        assertEquals("Nabi \u0635\u0644\u0649\u00a0\u0627\u0644\u0644\u0647 bersabda",
                KutipanBawaan.satukanArab("Nabi \u0635\u0644\u0649 \u0627\u0644\u0644\u0647 bersabda"));
    }
}
