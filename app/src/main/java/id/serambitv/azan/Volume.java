package id.serambitv.azan;

import android.content.Context;
import android.media.AudioManager;

/** Volume azan: ikut volume TV, atau tingkat tetap yang dikembalikan setelah azan. */
final class Volume {
    static final int FOLLOW_TV = -1;

    /** Naik turun satu persen; "ikut volume TV" berada sebelum 1 dan sesudah 100. */
    static int geser(int percent, int arah) {
        int baru = Baris.langkah(percent == FOLLOW_TV ? 0 : percent, arah, 0, 100);
        return baru == 0 ? FOLLOW_TV : baru;
    }

    static int level(int percent, int max) {
        return Math.max(1, Math.min(max, Math.round(max * percent / 100f)));
    }

    static int saved(Context c) {
        return Updater.prefs(c).getInt("volume", FOLLOW_TV);
    }

    static String label(Context c, int percent) {
        return percent == FOLLOW_TV ? c.getString(R.string.ikut_volume) : percent + "%";
    }

    /** Pasang volume azan; hasilnya dijalankan untuk mengembalikan volume semula. */
    static Runnable apply(Context c, int percent) {
        if (percent == FOLLOW_TV) return () -> { };
        AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        int stream = AudioManager.STREAM_MUSIC;
        boolean muted = am.isStreamMute(stream);
        int before = am.getStreamVolume(stream);
        int set = level(percent, am.getStreamMaxVolume(stream));
        if (muted) am.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, 0);
        am.setStreamVolume(stream, set, 0);
        return () -> {
            // Kalau volume diubah dengan remote selagi azan, biarkan pilihan itu.
            if (am.getStreamVolume(stream) != set) return;
            am.setStreamVolume(stream, before, 0);
            if (muted) am.adjustStreamVolume(stream, AudioManager.ADJUST_MUTE, 0);
        };
    }
}