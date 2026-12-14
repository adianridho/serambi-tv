package id.serambitv.azan;

import static org.junit.Assert.*;

import java.time.LocalDate;
import org.junit.Test;

public class MomenTest {
    static LocalDate d(String s) { return LocalDate.parse(s); }

    // Tanggal dari Kalender Hijriah Indonesia terbitan Kemenag.
    @Test public void followsKemenagCalendar() {
        assertEquals("5 Rajab 1448 H", Hijri.label(d("2026-12-14"), 0));
        assertEquals("30 Ramadan 1448 H", Hijri.label(d("2027-03-09"), 0));
        assertEquals("1 Syawal 1448 H", Hijri.label(d("2027-03-10"), 0));
        assertEquals("1 Muharam 1449 H", Hijri.label(d("2027-06-06"), 0));
        assertEquals("21 Jumadilakhir 1448 H", Hijri.label(d("2026-12-01"), 0));
    }

    @Test public void hariIni14Desember() {
        Hijri.Hitung h = Hijri.terdekat(d("2026-12-14"), 0);
        assertEquals(Hijri.Momen.ISRA_MIKRAJ, h.momen);
        assertEquals(22, h.hari);
        assertEquals(56, Hijri.hariKeRamadan(d("2026-12-14"), 0));
    }

    @Test public void selamaRamadanHitungMundurnyaHilang() {
        assertEquals(-1, Hijri.hariKeRamadan(d("2027-02-08"), 0));
        assertEquals(Hijri.Momen.NUZULUL_QURAN, Hijri.terdekat(d("2027-02-08"), 0).momen);
    }

    @Test public void satuSyawalMunculLagi() {
        assertTrue(Hijri.hariKeRamadan(d("2027-03-10"), 0) > 300);
        assertEquals(Hijri.Momen.IDULFITRI, Hijri.terdekat(d("2027-03-10"), 0).momen);
        assertEquals(0, Hijri.terdekat(d("2027-03-10"), 0).hari);
    }

    // Asyura (10 Muharam) dan Nisfu Syakban tidak dihitung.
    @Test public void hanyaEnamHariBesar() {
        assertEquals(6, Hijri.Momen.values().length);
        assertEquals(Hijri.Momen.MAULID, Hijri.terdekat(d("2027-06-07"), 0).momen);
    }
}
