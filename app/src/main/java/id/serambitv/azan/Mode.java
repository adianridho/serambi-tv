package id.serambitv.azan;

import android.content.Context;
import android.content.SharedPreferences;

/** Mode aplikasi. Hanya Muslim dan Masjid yang membunyikan azan. */
enum Mode {
    UMUM, MUSLIM, MASJID;

    /** null bila belum pernah memilih. Pemasangan lama yang sudah punya kota dianggap Muslim. */
    static Mode dari(String simpanan, boolean adaKota) {
        for (Mode m : values()) if (m.name().equals(simpanan)) return m;
        return adaKota ? MUSLIM : null;
    }

    /** Mode yang bisa dipilih di layar. Masjid menyusul bersama layarnya. */
    static java.util.List<Mode> ditawarkan() {
        return java.util.Arrays.asList(UMUM, MUSLIM);
    }

    boolean azan() {
        return this != UMUM;
    }

    static Mode saved(Context c) {
        SharedPreferences p = Updater.prefs(c);
        return dari(p.getString("mode", ""), !p.getString("kabko", "").isEmpty());
    }
}
