package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BahasaTest {
    @Test public void pilihanMenang() { assertEquals("en", Bahasa.pilih("en", "in")); }

    @Test public void ikutSistem() {
        assertEquals("id", Bahasa.pilih("", "in"));
        assertEquals("id", Bahasa.pilih("", "id"));
        assertEquals("ms", Bahasa.pilih("", "ms"));
        assertEquals("en", Bahasa.pilih("", "zh"));
    }

    @Test public void nilaiTakDikenalIkutSistem() { assertEquals("ms", Bahasa.pilih("xx", "ms")); }
}
