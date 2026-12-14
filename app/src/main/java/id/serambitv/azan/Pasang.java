package id.serambitv.azan;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Sisi Android dari pembaruan: menarik pembaruan.json dan memasang APK rilis. */
final class Pasang {
    static String repo(Context c) {
        return c.getString(R.string.repo_github);
    }

    /** Tarik pembaruan.json terbaru; bila gagal pakai yang terakhir tersimpan. Di luar thread utama. */
    static Pembaruan tarik(Context c) {
        String repo = repo(c);
        if (repo.isEmpty()) return null;
        SharedPreferences p = Updater.prefs(c);
        try (InputStream in = buka(Pembaruan.alamat(repo))) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            for (int n; (n = in.read(b)) > 0; ) {
                out.write(b, 0, n);
                if (out.size() > 1 << 20) throw new IOException("pembaruan.json terlalu besar");
            }
            String json = new String(out.toByteArray(), StandardCharsets.UTF_8);
            Pembaruan baru = Pembaruan.baca(json, repo);
            if (baru != null) {
                p.edit().putString("pembaruan_json", json).apply();
                return baru;
            }
        } catch (IOException e) {
            Log.w(WatchService.TAG, "pembaruan tidak terbaca", e);
        }
        return tersimpan(c);
    }

    static Pembaruan tersimpan(Context c) {
        String repo = repo(c);
        return repo.isEmpty() ? null : Pembaruan.baca(Updater.prefs(c).getString("pembaruan_json", ""), repo);
    }

    private static InputStream buka(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(15_000);
        h.setReadTimeout(30_000);
        if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode() + " " + url);
        return h.getInputStream();
    }

    static String versi(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }

    @SuppressWarnings("deprecation") // minSdk 26 belum punya getLongVersionCode
    static boolean lebihBaru(Context c, Pembaruan p) {
        try {
            return p != null && p.apk != null
                    && p.versiKode > c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionCode;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** Sistem menambahkan status ke intent hasil, jadi sejak Android 12 harus boleh diubah. */
    static int bendera(int sdk) {
        return PendingIntent.FLAG_UPDATE_CURRENT | (sdk >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
    }

    /** Unduh APK, cocokkan sidiknya, lalu serahkan ke sistem; TV meminta persetujuan pengguna. */
    static boolean pasang(Context c, Pembaruan p) {
        PackageInstaller installer = c.getPackageManager().getPackageInstaller();
        int id = -1;
        try {
            PackageInstaller.SessionParams params =
                    new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            params.setAppPackageName(c.getPackageName());
            id = installer.createSession(params);
            try (PackageInstaller.Session s = installer.openSession(id)) {
                MessageDigest sidik = Pembaruan.digest();
                try (InputStream in = buka(p.apk); OutputStream out = s.openWrite("apk", 0, -1)) {
                    byte[] b = new byte[65536];
                    long total = 0;
                    for (int n; (n = in.read(b)) > 0; ) {
                        if ((total += n) > 200L << 20) throw new IOException("APK terlalu besar");
                        sidik.update(b, 0, n);
                        out.write(b, 0, n);
                    }
                    s.fsync(out);
                }
                if (!Pembaruan.hex(sidik.digest()).equals(p.sha256)) throw new IOException("sidik APK tidak cocok");
                s.commit(PendingIntent.getBroadcast(c, id, new Intent(c, Hasil.class),
                        bendera(Build.VERSION.SDK_INT)).getIntentSender());
            }
            return true;
        } catch (IOException | RuntimeException e) {
            // Aplikasi tidak boleh jatuh: layanan azan ikut mati.
            Log.w(WatchService.TAG, "pemasangan pembaruan gagal", e);
            if (id >= 0) {
                try {
                    installer.abandonSession(id);
                } catch (SecurityException ignored) { }
            }
            return false;
        }
    }

    public static final class Hasil extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            int status = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent tanya = i.getParcelableExtra(Intent.EXTRA_INTENT);
                if (tanya != null) c.startActivity(tanya.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } else if (status != PackageInstaller.STATUS_SUCCESS) {
                Log.w(WatchService.TAG, "pembaruan ditolak: " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
            }
        }
    }
}
