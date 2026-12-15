package id.serambitv.azan;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Rekaman azan milik pemilik TV: adzan/*.mp3 dan adzan/subuh/*.mp3. */
final class Sounds {
    static final String BUILT_IN = "bawaan";
    /** Pilihan "tanpa azan" untuk satu waktu salat. */
    static final String OFF = "mati";

    /** Layar azan tetap tampil saat berbuka, walau azan Maghrib dimatikan. */
    static boolean tampil(String saved, boolean berbuka) {
        return berbuka || !OFF.equals(saved);
    }

    static File dir(File root, Schedule.Prayer p) {
        return p == Schedule.Prayer.SUBUH ? new File(root, "subuh") : root;
    }

    static List<String> list(File dir) {
        List<String> out = new ArrayList<>();
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isFile() && f.getName().toLowerCase(Locale.ROOT).endsWith(".mp3")) out.add(f.getName());
            }
        }
        Collections.sort(out, String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    /** Berkas yang diputar, atau null untuk rekaman bawaan. */
    static File choose(File root, Schedule.Prayer p, String saved) {
        if (BUILT_IN.equals(saved) || OFF.equals(saved)) return null;
        File dir = dir(root, p);
        List<String> files = list(dir);
        if (files.contains(saved)) return new File(dir, saved);
        // Pilihan pemilik dari rekaman yang dipasang skrip.
        String utama = p == Schedule.Prayer.SUBUH ? "subuh-2.mp3" : "azan-1.mp3";
        if ((saved == null || saved.isEmpty()) && files.contains(utama)) return new File(dir, utama);
        // Lafaz Subuh berbeda, jadi Subuh selalu mengutamakan folder subuh.
        if (p == Schedule.Prayer.SUBUH && !files.isEmpty()) return new File(dir, files.get(0));
        return null;
    }

    static String label(String file) {
        return file.replaceAll("(?i)\\.mp3$", "").replaceAll("[-_]+", " ");
    }
}
