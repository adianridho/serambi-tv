package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class KemenagTest {
    static final String DAY = "{\"imsak\":\"04:00\",\"subuh\":\"04:10\",\"dhuha\":\"05:59\",\"terbit\":\"05:30\",\"dzuhur\":\"11:51\",\"ashar\":\"15:17\",\"maghrib\":\"18:05\",\"isya\":\"19:20\"}";

    @Test public void listSkipsPusat() throws Exception {
        List<Kemenag.Item> l = Kemenag.parseList("{\"data\":[{\"id\":\"a\",\"name\":\"PUSAT\"},{\"id\":\"b\",\"name\":\"ACEH\"}]}");
        assertEquals(1, l.size());
        assertEquals("ACEH", l.get(0).name);
        assertEquals("b", l.get(0).id);
    }

    @Test public void monthBecomesCsvSorted() throws Exception {
        String json = "{\"status\":1,\"data\":{\"2026-12-15\":" + DAY + ",\"2026-12-14\":" + DAY + "}}";
        assertEquals(Arrays.asList("2026-12-14,04:10,11:51,15:17,18:05,19:20,04:00,05:30,05:59", "2026-12-15,04:10,11:51,15:17,18:05,19:20,04:00,05:30,05:59"),
                Kemenag.parseMonth(json));
    }

    @Test(expected = Exception.class) public void failedStatusIsError() throws Exception {
        Kemenag.parseMonth("{\"status\":0,\"data\":{}}");
    }

    @Test public void mergePrefersFreshAndDropsOld() {
        String old = "2026-12-01,1,1,1,1,1\n2026-12-14,old\n2027-03-01,keep";
        assertEquals("2026-12-14,new\n2027-03-01,keep\n",
                Kemenag.merge(old, Arrays.asList("2026-12-14,new"), LocalDate.parse("2026-12-14")));
    }

    @Test public void zones() {
        assertEquals("Asia/Jakarta", Kemenag.zone("DKI JAKARTA").getId());
        assertEquals("Asia/Jakarta", Kemenag.zone("KALIMANTAN BARAT").getId());
        assertEquals("Asia/Makassar", Kemenag.zone("BALI").getId());
        assertEquals("Asia/Jayapura", Kemenag.zone("PAPUA BARAT").getId());
    }
}
