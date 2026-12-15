package id.serambitv.azan;

import android.content.Context;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Latar screensaver dan beranda: foto menurut kategori, album pemilik, atau video di files/video. */
final class Latar {
    static final String[] IDS = { "masjid", "pemandangan", "album", "api", "air", "akuarium" };
    static final int DETIK_MIN = 10, DETIK_MAKS = 300;

    /** Pilihan yang berlaku untuk mode itu, yang pertama adalah bawaannya. */
    static List<String> pilihan(Mode m) {
        List<String> out = new ArrayList<>(Arrays.asList(IDS));
        if (m == Mode.UMUM) out.remove("masjid");
        return out;
    }

    static String dari(String simpanan, Mode m) {
        List<String> boleh = pilihan(m);
        return boleh.contains(simpanan) ? simpanan : boleh.get(0);
    }

    static int slide(long millis, int detik, int jumlah) {
        return (int) ((millis / (detik * 1000L)) % jumlah);
    }

    static String saved(Context c) {
        return dari(Updater.prefs(c).getString("latar", ""), Mode.saved(c));
    }

    static int detik(Context c) {
        return Updater.prefs(c).getInt("ganti_foto", 30);
    }

    static String label(Context c, String id) {
        String[] nama = c.getResources().getStringArray(R.array.latar_pilihan);
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return nama[i];
        return nama[0];
    }

    /** Folder album pemilik: Android/data/id.serambitv.azan/files/album. */
    static File album(Context c) {
        return new File(c.getExternalFilesDir(null), "album");
    }

    /** Berkas video pilihan itu, atau null bila pilihannya foto atau videonya belum dikirim ke TV. */
    static File video(Context c, String id) {
        File f = new File(c.getExternalFilesDir(null), "video/" + id + ".webm");
        return f.isFile() ? f : null;
    }
}
