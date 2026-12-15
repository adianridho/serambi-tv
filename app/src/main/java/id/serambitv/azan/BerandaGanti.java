package id.serambitv.azan;

/**
 * Beranda Google TV tidak dimatikan (di sebagian model itu berujung reset pabrik);
 * begitu ia tampil, beranda Serambi dibuka di atasnya.
 */
final class BerandaGanti {
    private static final java.util.List<String> BAWAAN = java.util.Arrays.asList(
            "com.google.android.apps.tv.launcherx.home.HomeActivity",
            "com.google.android.tvlauncher.MainActivity",
            "com.google.android.leanbacklauncher.MainActivity");

    /** Alasan yang disertakan Android pada siaran "tutup dialog sistem". */
    static boolean tombolHome(boolean aktif, String alasan) {
        return aktif && "homekey".equals(alasan);
    }

    static boolean ambilAlih(boolean aktif, CharSequence paket, CharSequence kelas) {
        return aktif && paket != null && kelas != null
                && BAWAAN.contains(kelas.toString()) && kelas.toString().startsWith(paket + ".");
    }
}
