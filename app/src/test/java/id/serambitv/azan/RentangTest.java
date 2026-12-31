package id.serambitv.azan;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.time.LocalDateTime;
import org.junit.Test;

public class RentangTest {
    // 2027-02-10 adalah hari Rabu.
    private final Schedule s = Schedule.parse("2027-02-09,04:40,12:10,15:25,18:18,19:28\n"
            + "2027-02-10,04:40,12:10,15:25,18:18,19:28\n2027-02-11,04:40,12:10,15:25,18:18,19:28\n");

    private static LocalDateTime t(String jam) { return LocalDateTime.parse("2027-02-10T" + jam); }

    private static Rentang r(Schedule.Prayer a, int m, Schedule.Prayer b, int n, int hari) {
        return new Rentang(new Rentang.Titik(a, m), new Rentang.Titik(b, n), hari);
    }

    @Test public void dariWaktuSalatMelewatiTengahMalam() {
        Rentang malam = r(Schedule.Prayer.ISYA, 60, Schedule.Prayer.SUBUH, -30, 127);
        assertEquals(false, malam.berlaku(s, t("20:27:59")));
        assertEquals(true, malam.berlaku(s, t("20:28:00")));
        assertEquals(true, malam.berlaku(s, t("00:30:00")));
        assertEquals(true, malam.berlaku(s, t("04:09:59")));
        assertEquals(false, malam.berlaku(s, t("04:10:00")));
        assertEquals(false, malam.berlaku(Schedule.parse(""), t("23:00:00")));
    }

    // Seperti contoh pengurus: 20:00 sampai 10:30, tanpa butuh jadwal salat.
    @Test public void jamBebas() {
        Rentang x = r(null, 20 * 60, null, 10 * 60 + 30, 127);
        Schedule kosong = Schedule.parse("");
        assertEquals(true, x.berlaku(kosong, t("20:00:00")));
        assertEquals(true, x.berlaku(kosong, t("10:29:59")));
        assertEquals(false, x.berlaku(kosong, t("10:30:00")));
        assertEquals(false, x.berlaku(kosong, t("19:59:59")));
    }

    @Test public void campuranJamDanSalat() {
        Rentang x = r(Schedule.Prayer.ISYA, 40, null, 21 * 60, 127);
        assertEquals(true, x.berlaku(s, t("20:30:00")));
        assertEquals(false, x.berlaku(s, t("21:00:00")));
    }

    // Hari dihitung dari saat mulai: malam Selasa berlanjut sampai Rabu pagi.
    @Test public void hariTertentu() {
        Rentang selasa = r(null, 20 * 60, null, 5 * 60, 1 << 1);
        assertEquals(true, selasa.berlaku(s, t("03:00:00")));
        assertEquals(false, selasa.berlaku(s, t("21:00:00")));
        assertEquals(false, r(null, 0, null, 1439, 0).berlaku(s, t("12:00:00")));
    }

    @Test public void tersimpanDiDataMasjid() {
        String isi = "{\"redupJadwal\":[{\"nama\":\"Malam\",\"gaya\":\"GELAP\",\"mulai\":{\"menit\":1200},\"selesai\":{\"salat\":\"SUBUH\",\"menit\":-30}}],"
                + "\"jadwalAktif\":true,\"jadwal\":[{\"nama\":\"Sore\",\"mulai\":{\"salat\":\"ASHAR\",\"menit\":20},\"selesai\":{\"salat\":\"MAGHRIB\",\"menit\":-5},"
                + "\"isi\":[\"kas\",\"poster:p-1.jpg\",\"poster:../x\",\"kas\"]}]}";
        MasjidData d = MasjidData.baca(MasjidData.baca(isi).json());
        assertEquals(MasjidData.Gaya.GELAP, d.redupKini(s, t("22:00:00")).gaya);
        assertNull(d.redupKini(s, t("12:00:00")));
        // Nama yang tidak sah dan pengulangan dibuang.
        assertEquals(java.util.Arrays.asList("kas", "poster:p-1.jpg"), d.isiKini(s, t("16:00:00")));
        assertEquals(0, d.isiKini(s, t("18:14:00")).size());
        assertEquals(false, d.bersuara("kas", s, t("16:00:00")));
        MasjidData bunyi = MasjidData.baca(MasjidData.baca(isi.replace("\"nama\":\"Sore\"", "\"suara\":true")).json());
        assertEquals(true, bunyi.bersuara("kas", s, t("16:00:00")));
        assertEquals(false, bunyi.bersuara("kas", s, t("18:14:00")));
        assertNull(MasjidData.baca("{\"redupJadwal\":[{\"mulai\":{\"salat\":\"X\",\"menit\":1},\"selesai\":{\"menit\":1}}]}"));
    }
}
