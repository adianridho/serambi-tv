package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class FolderTest {
    @Rule public final TemporaryFolder akar = new TemporaryFolder();

    @Test public void dibuatBilaBelumAda() {
        File f = MainActivity.folder(akar.getRoot(), "adzan");
        assertEquals("adzan", f.getName());
        assertTrue(f.isDirectory());
        assertEquals(f, MainActivity.folder(akar.getRoot(), "adzan"));
    }

    // Nama yang tidak bisa dipakai dilewati, dan pilihannya tetap sama setiap kali dipanggil.
    @Test public void namaTerhalangMemakaiYangBerikutnya() throws Exception {
        assertTrue(new File(akar.getRoot(), "adzan").createNewFile());
        assertEquals("adzan-2", MainActivity.folder(akar.getRoot(), "adzan").getName());
        assertEquals("adzan-2", MainActivity.folder(akar.getRoot(), "adzan").getName());
    }
}
