package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class MasjidDataTest {
    private static final String ISI = "{\"nama\":\"Al-Ikhlas\",\"saldoAwal\":12500000,"
            + "\"transaksi\":[{\"ket\":\"Kotak Jumat\",\"jumlah\":3450000},{\"ket\":\"Listrik\",\"jumlah\":-1350000}]}";

    @Test public void saldoDanRingkasan() {
        MasjidData d = MasjidData.baca(ISI);
        assertEquals("Al-Ikhlas", d.nama);
        assertEquals(3450000, d.masuk());
        assertEquals(1350000, d.keluar());
        assertEquals(14600000, d.saldoAkhir());
    }

    @Test public void formatUang() {
        assertEquals("Rp14.600.000", MasjidData.uang("Rp", 14600000));
        assertEquals("-RM1.350", MasjidData.uang("RM", -1350));
        assertEquals("Rp0", MasjidData.uang("Rp", 0));
    }

    @Test public void bolakBalik() {
        assertEquals(14600000, MasjidData.baca(MasjidData.baca(ISI).json()).saldoAkhir());
    }

    @Test public void rusakDitolak() {
        assertNull(MasjidData.baca("bukan json"));
        assertNull(MasjidData.baca("{\"transaksi\":[{\"ket\":\"x\",\"jumlah\":\"banyak\"}]}"));
    }

    @Test public void teksDipotongDanDibersihkan() {
        String panjang = new String(new char[500]).replace('\0', 'a');
        MasjidData d = MasjidData.baca("{\"nama\":\"" + panjang + "\",\"teks\":\"baris1\\nbaris2\"}");
        assertEquals(60, d.nama.length());
        assertEquals("baris1 baris2", d.teks);
    }

    @Test public void terlaluBanyakTransaksiDitolak() {
        StringBuilder s = new StringBuilder("{\"transaksi\":[");
        for (int i = 0; i < 21; i++) s.append(i == 0 ? "" : ",").append("{\"ket\":\"a\",\"jumlah\":1}");
        assertNull(MasjidData.baca(s.append("]}").toString()));
    }

    @Test public void hanyaGambar() {
        assertEquals(true, MasjidData.gambar(new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0 }));
        assertEquals(true, MasjidData.gambar(new byte[] { (byte) 0x89, 'P', 'N', 'G' }));
        assertEquals(false, MasjidData.gambar("<html>".getBytes()));
        assertEquals(false, MasjidData.gambar(new byte[0]));
    }

    @Test public void kutipanDibacaDanDibatasi() {
        MasjidData d = MasjidData.baca("{\"kutipan\":[{\"sumber\":\"QS 2:183\",\"isi\":\"a\\nb\"},"
                + "{\"sumber\":\"x\",\"isi\":\"mati\",\"aktif\":false},{\"sumber\":\"y\",\"isi\":\"  \"}]}");
        // Isi kosong dibuang; aktif bila tidak disebut.
        assertEquals(2, d.kutipan.size());
        assertEquals("a b", d.kutipan.get(0).isi);
        assertEquals(1, d.kutipanAktif().size());
        assertEquals(false, MasjidData.baca(d.json()).kutipan.get(1).aktif);
    }

    @Test public void terlaluBanyakKutipanDitolak() {
        StringBuilder s = new StringBuilder("{\"kutipan\":[");
        for (int i = 0; i < 21; i++) s.append(i == 0 ? "" : ",").append("{\"isi\":\"a\"}");
        assertNull(MasjidData.baca(s.append("]}").toString()));
    }
}
