package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import org.junit.Test;

public class BarisTest {
    @Test public void umumTanpaBarisIbadah() {
        assertEquals(Arrays.asList(Baris.MODE, Baris.BAHASA, Baris.SAPAAN, Baris.LATAR, Baris.GANTI_FOTO, Baris.BERANDA, Baris.REMOTE, Baris.PEMBARUAN, Baris.PULIHKAN), Baris.untuk(Mode.UMUM));
    }

    @Test public void muslimLengkap() { assertEquals(21, Baris.untuk(Mode.MUSLIM).size()); }

    // Pemasangan baru harus bisa memilih kota.
    @Test public void belumMemilihModeTetapBisaPilihKota() { assertEquals(21, Baris.untuk(null).size()); }

    @Test public void geserMelingkar() {
        assertEquals(3, Baris.geser(0, -1, 4));
        assertEquals(0, Baris.geser(3, 1, 4));
    }

    // Server remote HP berjalan di layanan aksesibilitas, jadi mode Umum pun butuh peringatan.
    @Test public void peringatanLayanan() {
        assertEquals(true, Baris.perluLayanan(Mode.UMUM, false, true));
        assertEquals(false, Baris.perluLayanan(Mode.UMUM, false, false));
        assertEquals(true, Baris.perluLayanan(Mode.MUSLIM, false, false));
        assertEquals(true, Baris.perluLayanan(null, false, false));
        assertEquals(false, Baris.perluLayanan(Mode.MUSLIM, true, true));
    }

    // Activity yang digambar ulang sudah hancur tetapi tidak "finishing".
    @Test public void dialogHanyaUntukLayarYangMasihAda() {
        assertEquals(true, Baris.bolehDialog(false, false));
        assertEquals(false, Baris.bolehDialog(true, false));
        assertEquals(false, Baris.bolehDialog(false, true));
    }

    @Test public void masjidPunyaWaktuDanData() {
        java.util.List<Baris> m = Baris.untuk(Mode.MASJID);
        for (Baris b : new Baris[] { Baris.MUNDUR_SUBUH, Baris.IQOMAH_SUBUH, Baris.MUNDUR_ISYA, Baris.IQOMAH_ISYA, Baris.SALAT_SUBUH,
                Baris.SALAT_ISYA, Baris.JUMAT_MENIT, Baris.TATA_LETAK, Baris.TEMA, Baris.TAMPIL_KAS, Baris.TAMPIL_INFAK, Baris.DATA_HP })
            assertEquals(b.name(), true, m.contains(b));
        assertEquals(false, Baris.untuk(Mode.MUSLIM).contains(Baris.IQOMAH_SUBUH));
        assertEquals(false, Baris.untuk(Mode.MUSLIM).contains(Baris.TEMA));
        // Layar masjid tidak memakai sapaan.
        assertEquals(false, m.contains(Baris.SAPAAN));
    }
}
