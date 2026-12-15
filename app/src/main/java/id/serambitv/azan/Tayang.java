package id.serambitv.azan;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Aturan tayang layar masjid: giliran konten, jarak dari waktu azan, dan redup malam. */
final class Tayang {
    static final int DETIK = 20;

    /** Layar utama diselingi satu konten, agar jadwal tidak lama hilang. */
    static List<String> giliran(boolean kas, boolean infak, List<String> poster, int kutipan) {
        List<String> konten = new ArrayList<>();
        if (kas) konten.add("kas");
        if (infak) konten.add("infak");
        for (String p : poster) konten.add("poster:" + p);
        for (int i = 0; i < kutipan; i++) konten.add("kutipan:" + i);
        List<String> out = new ArrayList<>();
        for (String k : konten) {
            out.add("utama");
            out.add(k);
        }
        if (out.isEmpty()) out.add("utama");
        return out;
    }

    static String layar(List<String> giliran, long detik) {
        return giliran.get((int) (detik / DETIK % giliran.size()));
    }

    /** Konten tambahan hanya tayang bila sudah lewat "sesudah" menit dari azan terakhir dan belum masuk "sebelum" menit. */
    static boolean boleh(Schedule s, LocalDateTime now, int sebelum, int sesudah) {
        for (LocalDate hari : new LocalDate[] { now.toLocalDate().minusDays(1), now.toLocalDate(), now.toLocalDate().plusDays(1) }) {
            LocalTime[] t = s.times(hari);
            if (t == null) continue;
            for (LocalTime jam : t) {
                LocalDateTime azan = hari.atTime(jam);
                if (now.isAfter(azan.minusMinutes(sebelum)) && now.isBefore(azan.plusMinutes(sesudah))) return false;
            }
        }
        return true;
    }

    /** Malam: dari "sesudahIsya" menit setelah Isya sampai "sebelumSubuh" menit sebelum Subuh. */
    static boolean redup(Schedule s, LocalDateTime now, int sesudahIsya, int sebelumSubuh) {
        LocalDate hari = now.toLocalDate();
        for (LocalDate malam : new LocalDate[] { hari.minusDays(1), hari }) {
            LocalTime[] ini = s.times(malam), esok = s.times(malam.plusDays(1));
            if (ini == null || esok == null) continue;
            LocalDateTime mulai = malam.atTime(ini[Schedule.Prayer.ISYA.ordinal()]).plusMinutes(sesudahIsya);
            LocalDateTime usai = malam.plusDays(1).atTime(esok[Schedule.Prayer.SUBUH.ordinal()]).minusMinutes(sebelumSubuh);
            if (!now.isBefore(mulai) && now.isBefore(usai)) return true;
        }
        return false;
    }

    static boolean namaPoster(String nama) {
        return nama.matches("p-\\d{1,16}\\.jpg");
    }

    static List<String> urutPoster(String[] isi) {
        List<String> out = new ArrayList<>();
        if (isi != null) for (String n : isi) if (namaPoster(n)) out.add(n);
        out.sort(Comparator.comparingLong((String n) -> Long.parseLong(n.substring(2, n.length() - 4))));
        return out;
    }
}
