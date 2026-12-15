package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.time.LocalDateTime;
import org.junit.Test;

public class MasjidJadwalTest {
    // 2027-02-10 hari Rabu, 2027-02-12 hari Jumat.
    private final Schedule s = Schedule.parse(
            "2027-02-10,04:40,12:10,15:25,18:18,19:28\n2027-02-12,04:40,12:10,15:25,18:18,19:28\n");
    private final MasjidJadwal.Atur a = new MasjidJadwal.Atur(5, 10, 7, 15, 45);

    private String fase(String waktu) {
        MasjidJadwal.Keadaan k = MasjidJadwal.keadaan(s, LocalDateTime.parse(waktu), a);
        return k.fase + (k.salat == null ? "" : " " + k.salat + " " + k.sisa);
    }

    @Test public void jauhDariWaktuSalat() { assertEquals("BIASA", fase("2027-02-10T10:00:00")); }

    @Test public void hitungMundurAzan() { assertEquals("AZAN DZUHUR 300", fase("2027-02-10T12:05:00")); }

    @Test public void iqomahLaluSalatLaluSelesai() {
        assertEquals("IQOMAH DZUHUR 600", fase("2027-02-10T12:10:00"));
        assertEquals("SALAT DZUHUR 900", fase("2027-02-10T12:20:00"));
        assertEquals("BIASA", fase("2027-02-10T12:35:00"));
    }

    @Test public void maghribIqomahSendiri() { assertEquals("IQOMAH MAGHRIB 420", fase("2027-02-10T18:18:00")); }

    @Test public void tiapWaktuPunyaHitunganSendiri() {
        MasjidJadwal.Atur b = new MasjidJadwal.Atur(new int[] { 10, 3, 5, 0, 5 }, new int[] { 15, 8, 12, 5, 7 },
                new int[] { 15, 15, 15, 15, 15 }, 45);
        assertEquals(MasjidJadwal.Fase.AZAN, MasjidJadwal.keadaan(s, LocalDateTime.parse("2027-02-10T04:31:00"), b).fase);
        assertEquals(MasjidJadwal.Fase.BIASA, MasjidJadwal.keadaan(s, LocalDateTime.parse("2027-02-10T12:05:00"), b).fase);
        assertEquals(480, MasjidJadwal.keadaan(s, LocalDateTime.parse("2027-02-10T12:10:00"), b).sisa);
        assertEquals(720, MasjidJadwal.keadaan(s, LocalDateTime.parse("2027-02-10T15:25:00"), b).sisa);
        assertEquals(300, MasjidJadwal.keadaan(s, LocalDateTime.parse("2027-02-10T18:18:00"), b).sisa);
    }

    @Test public void jumatTanpaIqomah() {
        assertEquals("AZAN DZUHUR 60", fase("2027-02-12T12:09:00"));
        assertEquals("JUMAT DZUHUR 2700", fase("2027-02-12T12:10:00"));
        assertEquals("BIASA", fase("2027-02-12T12:55:00"));
    }

    @Test public void jadwalKosong() {
        assertEquals(MasjidJadwal.Fase.BIASA,
                MasjidJadwal.keadaan(Schedule.parse(""), LocalDateTime.parse("2027-02-10T12:10:00"), a).fase);
    }

    @Test public void lamaSalatPerWaktu() {
        MasjidJadwal.Atur b = new MasjidJadwal.Atur(new int[] { 5, 5, 5, 5, 5 }, new int[] { 10, 10, 10, 7, 10 },
                new int[] { 20, 5, 15, 10, 30 }, 45);
        assertEquals(1200, MasjidJadwal.keadaan(s, LocalDateTime.parse("2027-02-10T04:50:00"), b).sisa);
        assertEquals(300, MasjidJadwal.keadaan(s, LocalDateTime.parse("2027-02-10T12:20:00"), b).sisa);
        assertEquals(30, b.salat(Schedule.Prayer.ISYA));
    }
}
