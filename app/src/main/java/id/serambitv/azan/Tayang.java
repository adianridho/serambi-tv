package id.serambitv.azan;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Aturan tayang layar masjid: giliran konten dan jarak dari waktu azan. */
final class Tayang {
    static final int DETIK = 20;

    /** Urutan tayang. Bila diselingi, layar jadwal muncul sebelum tiap konten agar tidak lama hilang. */
    static List<String> giliran(List<String> konten, boolean selingi) {
        List<String> out = new ArrayList<>();
        for (String k : konten) {
            if (selingi) out.add("utama");
            out.add(k);
        }
        if (out.isEmpty()) out.add("utama");
        return out;
    }

    /** Semua konten yang ada, dipakai bila jadwal konten tidak dinyalakan. */
    static List<String> semua(boolean kas, boolean infak, List<String> poster, List<String> video) {
        List<String> konten = new ArrayList<>();
        if (kas) konten.add("kas");
        if (infak) konten.add("infak");
        for (String p : poster) konten.add("poster:" + p);
        for (String v : video) konten.add("video:" + v);
        konten.add("kutipan");
        return konten;
    }

    /** Berkas yang sudah dihapus dilewati; "kutipan" dijabarkan menjadi kutipan yang sedang aktif. */
    static List<String> jabarkan(List<String> isi, List<String> poster, List<String> video, int kutipan) {
        List<String> out = new ArrayList<>();
        for (String i : isi) {
            if (i.equals("kutipan")) for (int n = 0; n < kutipan; n++) out.add("kutipan:" + n);
            else if (i.startsWith("poster:") ? poster.contains(i.substring(7)) : !i.startsWith("video:") || video.contains(i.substring(6))) out.add(i);
        }
        return out;
    }

    /** Lama satu layar: video sampai habis, yang lain sesuai pilihan pengurus. */
    static int lama(String layar, int detik) {
        return layar.startsWith("video:") ? Math.max(1, detikVideo(layar.substring(6))) : detik;
    }

    static String layar(List<String> giliran, int lama, long detik) {
        long total = 0;
        for (String g : giliran) total += lama(g, lama);
        long pos = detik % total;
        for (String g : giliran) {
            pos -= lama(g, lama);
            if (pos < 0) return g;
        }
        return giliran.get(0);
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

    static boolean namaPoster(String nama) {
        return nama.matches("p-\\d{1,16}\\.jpg");
    }

    /** Nama video memuat lamanya: v-waktu-detik.mp4. */
    static boolean namaVideo(String nama) {
        return nama.matches("v-\\d{1,16}-\\d{1,5}\\.mp4");
    }

    static int detikVideo(String nama) {
        return namaVideo(nama) ? Integer.parseInt(nama.substring(nama.lastIndexOf('-') + 1, nama.length() - 4)) : 0;
    }

    static boolean namaIsi(String i) {
        return i.equals("kas") || i.equals("infak") || i.equals("kutipan") || i.startsWith("poster:") && namaPoster(i.substring(7))
                || i.startsWith("video:") && namaVideo(i.substring(6));
    }

    static List<String> urutVideo(String[] isi) {
        List<String> out = new ArrayList<>();
        if (isi != null) for (String n : isi) if (namaVideo(n)) out.add(n);
        out.sort(Comparator.comparingLong((String n) -> Long.parseLong(n.substring(2, n.lastIndexOf('-')))));
        return out;
    }

    static List<String> urutPoster(String[] isi) {
        List<String> out = new ArrayList<>();
        if (isi != null) for (String n : isi) if (namaPoster(n)) out.add(n);
        out.sort(Comparator.comparingLong((String n) -> Long.parseLong(n.substring(2, n.length() - 4))));
        return out;
    }
}
