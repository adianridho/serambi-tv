package id.serambitv.azan;

import static org.junit.Assert.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class KalenderTest {
    private static LocalDate d(String s) { return LocalDate.parse(s); }

    private static String tgl(String id, String hari) { return Hijri.label(d(hari), Kalender.dasar(id)); }

    // Tanggal 15 Desember 2026 menurut masing-masing lembaga.
    @Test public void tiapLembagaPunyaTanggalSendiri() {
        assertEquals("6 Rajab 1448 H", tgl("ID", "2026-12-15"));
        assertEquals("6 Rajab 1448 H", tgl("MD", "2026-12-15"));
        assertEquals("5 Rajab 1448 H", tgl("NU", "2026-12-15"));
        assertEquals("5 Rajab 1448 H", tgl("MY", "2026-12-15"));
        assertEquals("5 Rajab 1448 H", tgl("SG", "2026-12-15"));
        assertEquals("5 Rajab 1448 H", tgl("BN", "2026-12-15"));
        assertEquals("30 Jumadilakhir 1448 H", tgl("NU", "2026-12-10"));
    }

    @Test public void kalenderSetahunKedepan() {
        // KHGT: Idulfitri 9 Maret, Kemenag dan MUIS 10 Maret.
        assertEquals("1 Syawal 1448 H", tgl("MD", "2027-03-09"));
        assertEquals("30 Ramadan 1448 H", tgl("ID", "2027-03-09"));
        assertEquals("1 Syawal 1448 H", tgl("SG", "2027-03-10"));
        assertEquals("1 Syakban 1448 H", tgl("SG", "2027-01-10"));
        assertEquals("1 Syakban 1448 H", tgl("ID", "2027-01-09"));
        assertEquals("1 Syakban 1449 H", tgl("MD", "2027-12-29"));
    }

    @Test public void pengumumanMengalahkanKalenderDasar() {
        Map<Integer, LocalDate> isbat = new HashMap<>();
        isbat.put(Kalender.kunci(1448, 9), d("2027-02-09"));
        Kalender k = Kalender.dasar("ID").tambah(isbat);
        assertEquals("30 Syakban 1448 H", Hijri.label(d("2027-02-08"), k));
        assertEquals("1 Ramadan 1448 H", Hijri.label(d("2027-02-09"), k));
        assertFalse(Hijri.isRamadan(d("2027-02-08"), k));
    }

    @Test public void koreksiManualTetapBerlaku() {
        assertEquals("7 Rajab 1448 H", Hijri.label(d("2026-12-15"), Kalender.dasar("ID").geser(1)));
    }

    @Test public void awalBulanDariDataHarianKebalSalahKetik() {
        Map<LocalDate, int[]> hari = new HashMap<>();
        hari.put(d("2026-12-13"), new int[] { 1448, 7, 3 });
        hari.put(d("2026-12-14"), new int[] { 1448, 7, 4 });
        hari.put(d("2026-12-15"), new int[] { 1448, 7, 9 });
        assertEquals(d("2026-12-11"), Kalender.dariHarian(hari).get(Kalender.kunci(1448, 7)));
    }

    @Test public void namaBulanDariBerbagaiEjaan() {
        assertArrayEquals(new int[] { 1448, 7, 5 }, Kalender.baca("5 Rejab 1448 H"));
        assertArrayEquals(new int[] { 1448, 7, 6 }, Kalender.baca("6 Rajab 1448 H"));
        assertArrayEquals(new int[] { 1447, 8, 1 }, Kalender.baca("1 Sya'ban 1447"));
        assertArrayEquals(new int[] { 1447, 10, 2 }, Kalender.baca("2 Syawal 1447"));
        assertArrayEquals(new int[] { 1448, 5, 1 }, Kalender.baca("1 Jamadilawal 1448H"));
        assertArrayEquals(new int[] { 1448, 6, 1 }, Kalender.baca("1 Jumadilakhir 1448 H"));
        assertArrayEquals(new int[] { 1448, 11, 1 }, Kalender.baca("1 Zulkaedah 1448"));
        assertNull(Kalender.baca("1 Rbiulawal 1448 H"));
        assertNull(Kalender.baca(""));
    }

    @Test public void simpanDanBacaKembali() {
        Map<Integer, LocalDate> m = new HashMap<>();
        m.put(Kalender.kunci(1448, 7), d("2026-12-11"));
        m.put(Kalender.kunci(1448, 12), d("2027-05-08"));
        assertEquals(m, Kalender.dariTeks(Kalender.keTeks(m)));
        assertTrue(Kalender.dariTeks("").isEmpty());
        assertTrue(Kalender.dariTeks("rusak;1448-13=x").isEmpty());
    }

    @Test public void pilihanKalender() {
        assertEquals("ID", Kalender.id(Negara.ID, ""));
        assertEquals("NU", Kalender.id(Negara.ID, "NU"));
        assertEquals("MD", Kalender.id(Negara.ID, "MD"));
        assertEquals("MY", Kalender.id(Negara.MY, "NU"));
        assertEquals("BN", Kalender.id(Negara.BN, ""));
    }
}
