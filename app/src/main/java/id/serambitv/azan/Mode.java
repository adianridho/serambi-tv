package id.serambitv.azan;

import android.content.Context;
import android.content.SharedPreferences;

/** Mode aplikasi. Hanya Muslim dan Masjid yang membunyikan azan. */
enum Mode {
    UMUM, MUSLIM, MASJID;

    /**
     * Pemasangan baru langsung Muslim. TV yang diperbarui dari versi lama tanpa pernah memilih mode
     * dan kota tetap Umum, agar tampilannya tidak berubah sendiri.
     */
    static Mode dari(String simpanan, boolean adaKota, boolean pembaruan) {
        for (Mode m : values()) if (m.name().equals(simpanan)) return m;
        return pembaruan && !adaKota ? UMUM : MUSLIM;
    }

    /** Mode yang bisa dipilih di layar. */
    static java.util.List<Mode> ditawarkan() {
        return java.util.Arrays.asList(UMUM, MUSLIM, MASJID);
    }

    boolean azan() {
        return this != UMUM;
    }

    static Mode saved(Context c) {
        SharedPreferences p = Updater.prefs(c);
        String simpanan = p.getString("mode", "");
        if (!simpanan.isEmpty()) return dari(simpanan, false, false);
        Mode m = dari("", !p.getString("kabko", "").isEmpty(), pembaruan(c));
        // Disimpan sekali, supaya pembaruan berikutnya tidak mengubah mode pemasangan baru.
        p.edit().putString("mode", m.name()).apply();
        return m;
    }

    private static boolean pembaruan(Context c) {
        try {
            android.content.pm.PackageInfo i = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return i.lastUpdateTime != i.firstInstallTime;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return false;
        }
    }
}
