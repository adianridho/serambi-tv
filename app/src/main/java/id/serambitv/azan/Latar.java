package id.serambitv.azan;

import android.content.Context;

import java.io.File;

/** Latar screensaver: foto masjid, atau salah satu video di files/video. */
final class Latar {
    static final String[] IDS = { "foto", "api", "air", "akuarium" };
    static final String[] LABELS = { "Foto masjid", "Video api unggun", "Video air terjun", "Video akuarium" };

    static String saved(Context c) {
        return Updater.prefs(c).getString("latar", "foto");
    }

    static String label(String id) {
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return LABELS[i];
        return LABELS[0];
    }

    /** Berkas video pilihan itu, atau null bila "foto" atau videonya belum dikirim ke TV. */
    static File video(Context c, String id) {
        if ("foto".equals(id)) return null;
        File f = new File(c.getExternalFilesDir(null), "video/" + id + ".webm");
        return f.isFile() ? f : null;
    }
}