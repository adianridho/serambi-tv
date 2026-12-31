package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.junit.Test;

public class KelompokTest {
    // Pengaturan yang tidak masuk halaman mana pun tidak akan bisa dibuka.
    @Test public void semuaBarisTepatSekali() {
        for (Mode m : new Mode[] { Mode.MUSLIM, Mode.MASJID }) {
            List<Baris> semua = Baris.untuk(m, Negara.ID), dapat = new ArrayList<>(Kelompok.isi(semua, null));
            for (Kelompok k : Kelompok.untuk(m, semua)) dapat.addAll(Kelompok.isi(semua, k));
            assertEquals(semua.size(), dapat.size());
            assertEquals(new HashSet<>(semua), new HashSet<>(dapat));
        }
    }

    @Test public void halamanDepanPendek() {
        assertEquals(Arrays.asList(Baris.MODE, Baris.BAHASA, Baris.NEGARA, Baris.LOKASI),
                Kelompok.isi(Baris.untuk(Mode.MASJID, Negara.ID), null));
    }

    @Test public void halamanMenurutMode() {
        assertEquals(Arrays.asList(Kelompok.values()), Kelompok.untuk(Mode.MASJID, Baris.untuk(Mode.MASJID, Negara.ID)));
        assertEquals(Arrays.asList(Kelompok.AZAN, Kelompok.TAMPILAN, Kelompok.SISTEM),
                Kelompok.untuk(Mode.MUSLIM, Baris.untuk(Mode.MUSLIM, Negara.ID)));
        assertTrue(Kelompok.untuk(Mode.UMUM, Baris.untuk(Mode.UMUM, Negara.ID)).isEmpty());
    }
}
