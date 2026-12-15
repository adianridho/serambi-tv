package id.serambitv.azan;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Catatan perubahan yang ditinggalkan skrip pemasang di TV, dijadikan perintah pemulihan.
 * Berkasnya bisa diubah orang, jadi hanya bentuk yang dikenal persis yang dijalankan.
 */
final class Pulihkan {
    static final String BERKAS = "pulihkan.txt";

    private static final String PAKET = "[A-Za-z_]\\w*(?:\\.\\w+)+";
    private static final Pattern MATI = Pattern.compile("paket (" + PAKET + ")");
    private static final Pattern BERANDA = Pattern.compile("beranda (" + PAKET + "/[\\w.]+)");
    private static final Pattern ATUR = Pattern.compile(
            "atur (secure (?:screensaver_components|enabled_accessibility_services|accessibility_enabled)"
                    + "|system (?:time_12_24|screen_off_timeout)"
                    + "|global (?:window_animation_scale|transition_animation_scale|animator_duration_scale)) ([\\w./:]+)");

    static List<String> perintah(String catatan) {
        List<String> out = new ArrayList<>();
        for (String baris : catatan.split("\n")) {
            String s = baris.trim();
            Matcher m = MATI.matcher(s);
            if (m.matches()) {
                out.add("pm enable " + m.group(1));
            } else if ((m = BERANDA.matcher(s)).matches()) {
                out.add("cmd package set-home-activity " + m.group(1));
            } else if ((m = ATUR.matcher(s)).matches()) {
                out.add(m.group(2).equals("null") ? "settings delete " + m.group(1)
                        : "settings put " + m.group(1) + " " + m.group(2));
            }
        }
        return out;
    }

    /** Semua perintah dalam satu skrip; yang gagal meninggalkan satu baris GAGAL. */
    static String skrip(List<String> perintah) {
        StringBuilder s = new StringBuilder();
        for (String p : perintah) {
            if (s.length() > 0) s.append("; ");
            s.append(p).append(" >/dev/null 2>&1 || echo GAGAL");
        }
        return s.toString();
    }

    static int jumlahGagal(String keluaran) {
        int n = 0;
        for (String baris : keluaran.split("\n")) if (baris.trim().equals("GAGAL")) n++;
        return n;
    }
}
