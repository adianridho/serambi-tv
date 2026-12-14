package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.io.File;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SoundsBawaanTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test public void azanBawaanPemasang() throws Exception {
        File r = tmp.newFolder("adzan");
        new File(r, "subuh").mkdir();
        for (String n : new String[] { "azan-10.mp3", "azan-1.mp3", "subuh/subuh-1.mp3", "subuh/subuh-2.mp3" })
            new File(r, n).createNewFile();
        assertEquals("azan-1.mp3", Sounds.choose(r, Schedule.Prayer.ASHAR, "").getName());
        assertEquals("subuh-2.mp3", Sounds.choose(r, Schedule.Prayer.SUBUH, "").getName());
    }
}
