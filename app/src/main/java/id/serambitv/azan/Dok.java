package id.serambitv.azan;

import java.util.ArrayList;
import java.util.List;

/** Deretan aplikasi di beranda, dan sapaannya. */
final class Dok {
    // Aplikasi tontonan yang umum dipakai tampil paling depan, lalu Serambi TV, sesuai urutan ini.
    private static final String[] DEPAN = {
            "com\\.google\\.android\\.youtube\\.tv$", "netflix", "amazonvideo|primevideo", "vidio", "disney|hotstar", "^id\\.serambitv\\.azan$",
    };

    /** Tiap isi: { paket, nama }. Hasilnya daftar paket, tanpa yang ganda. */
    static List<String> urut(List<String[]> aplikasi) {
        List<String[]> a = new ArrayList<>(aplikasi);
        a.sort((x, y) -> {
            int c = Integer.compare(peringkat(x[0]), peringkat(y[0]));
            return c != 0 ? c : x[1].compareToIgnoreCase(y[1]);
        });
        List<String> out = new ArrayList<>();
        for (String[] x : a) if (!out.contains(x[0])) out.add(x[0]);
        return out;
    }

    private static int peringkat(String paket) {
        for (int i = 0; i < DEPAN.length; i++)
            if (java.util.regex.Pattern.compile(DEPAN[i]).matcher(paket).find()) return i;
        return DEPAN.length;
    }

    /** Kata sapaan mengikuti jam dan bahasa; pemilik TV hanya mengisi kata sesudahnya (nama atau sebutan). */
    static String sapaan(String nama, String otomatis) {
        return nama == null || nama.trim().isEmpty() ? otomatis : otomatis + " " + nama.trim();
    }

    /** Sapaan: 0 pagi, 1 siang, 2 sore, 3 malam. */
    static int waktu(int jam) {
        return jam >= 4 && jam < 11 ? 0 : jam >= 11 && jam < 15 ? 1 : jam >= 15 && jam < 18 ? 2 : 3;
    }
}
