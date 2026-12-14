package id.serambitv.azan;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

import java.util.Locale;

/** Bahasa layar: id, ms, atau en. Bawaannya mengikuti bahasa TV. */
final class Bahasa {
    static String pilih(String simpanan, String sistem) {
        if ("id".equals(simpanan) || "ms".equals(simpanan) || "en".equals(simpanan)) return simpanan;
        if ("in".equals(sistem) || "id".equals(sistem)) return "id";
        return "ms".equals(sistem) ? "ms" : "en";
    }

    static String kode(Context c) {
        return pilih(Updater.prefs(c).getString("bahasa", ""),
                Resources.getSystem().getConfiguration().getLocales().get(0).getLanguage());
    }

    static Locale locale(Context c) {
        String k = kode(c);
        return "en".equals(k) ? Locale.ENGLISH : new Locale(k, "ms".equals(k) ? "MY" : "ID");
    }

    /** Context yang teksnya memakai bahasa pilihan. Dibuat ulang tiap menggambar agar gantinya langsung berlaku. */
    static Context wrap(Context c) {
        Configuration conf = new Configuration(c.getResources().getConfiguration());
        conf.setLocale(locale(c));
        return c.createConfigurationContext(conf);
    }
}
