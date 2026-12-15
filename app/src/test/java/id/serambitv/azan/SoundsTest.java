package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SoundsTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private File root() throws IOException {
        File r = tmp.newFolder("adzan");
        new File(r, "subuh").mkdir();
        new File(r, "b.mp3").createNewFile();
        new File(r, "a.MP3").createNewFile();
        new File(r, "catatan.txt").createNewFile();
        new File(r, "subuh/fajr.mp3").createNewFile();
        return r;
    }

    @Test public void listsOnlyMp3Sorted() throws IOException { assertEquals(Arrays.asList("a.MP3", "b.mp3"), Sounds.list(root())); }
    @Test public void missingDirIsEmpty() { assertEquals(0, Sounds.list(new File("tidak-ada")).size()); }
    @Test public void savedChoiceWins() throws IOException { assertEquals("b.mp3", Sounds.choose(root(), Schedule.Prayer.ASHAR, "b.mp3").getName()); }
    @Test public void defaultIsBuiltIn() throws IOException { assertNull(Sounds.choose(root(), Schedule.Prayer.ASHAR, "")); }
    @Test public void subuhDefaultsToSubuhFolder() throws IOException { assertEquals("fajr.mp3", Sounds.choose(root(), Schedule.Prayer.SUBUH, "").getName()); }
    @Test public void subuhIgnoresGeneralFile() throws IOException { assertEquals("fajr.mp3", Sounds.choose(root(), Schedule.Prayer.SUBUH, "b.mp3").getName()); }
    @Test public void builtInCanBeChosen() throws IOException { assertNull(Sounds.choose(root(), Schedule.Prayer.SUBUH, Sounds.BUILT_IN)); }
    @Test public void deletedFileFallsBack() throws IOException { assertNull(Sounds.choose(root(), Schedule.Prayer.ISYA, "hilang.mp3")); }
    // Azan bisa dimatikan per waktu salat.
    @Test public void dimatikanPerWaktu() {
        assertEquals(false, Sounds.tampil(Sounds.OFF, false));
        assertEquals(true, Sounds.tampil("", false));
        assertEquals(true, Sounds.tampil("azan-1.mp3", false));
        // Saat Ramadan, Maghrib tetap tampil untuk tanda berbuka.
        assertEquals(true, Sounds.tampil(Sounds.OFF, true));
    }
    @Test public void matiTidakMemutarApaPun() throws IOException { assertNull(Sounds.choose(root(), Schedule.Prayer.SUBUH, Sounds.OFF)); }

    @Test public void readableLabel() { assertEquals("Adzan mesir 1", Sounds.label("Adzan-mesir_1.mp3")); }
}
