package id.serambitv.azan;

import android.content.Context;
import android.media.MediaPlayer;

/** Bel lalu ucapan imsak atau berbuka. Berkas ucapan hanya ada bila disertakan saat APK dibangun. */
final class Suara {
    private MediaPlayer player;

    /** @param apa "imsak" atau "berbuka"; selesai selalu dipanggil, juga bila dibisukan. */
    void tanda(Context c, String apa, Runnable selesai) {
        boolean bel = Updater.prefs(c).getBoolean("tanda", true);
        int ucap = Updater.prefs(c).getBoolean("ucapan", true)
                ? c.getResources().getIdentifier("ucap_" + apa + "_" + Bahasa.kode(c), "raw", c.getPackageName()) : 0;
        putar(c, bel ? R.raw.bel : 0, () -> putar(c, ucap, selesai));
    }

    /** Bel saja, untuk contoh di pengaturan. */
    void bel(Context c) {
        putar(c, R.raw.bel, () -> { });
    }

    private void putar(Context c, int res, Runnable lalu) {
        stop();
        if (res != 0) player = MediaPlayer.create(c, res);
        if (player == null) {
            lalu.run();
            return;
        }
        player.setOnCompletionListener(p -> lalu.run());
        player.start();
    }

    void stop() {
        if (player != null) player.release();
        player = null;
    }
}
