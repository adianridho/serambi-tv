package id.serambitv.azan;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.util.Base64;
import android.util.Log;
import android.view.KeyEvent;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Collections;

/** Remote HP di dalam layanan aksesibilitas: server web + tombol lewat ADB ke TV sendiri. */
final class Remote implements RemoteServer.Actions {
    static final int PORT = 8787;

    private final AccessibilityService service;
    private final RemoteServer server;
    private AdbLink link;

    private Remote(AccessibilityService service) throws IOException {
        this.service = service;
        server = new RemoteServer(new RemoteAuth(pin(service), System::currentTimeMillis), page(service), this,
                new MasjidSimpan(service));
        server.start(PORT);
    }

    static boolean enabled(Context c) {
        return Updater.prefs(c).getBoolean("remote", false);
    }

    /** Menyalakan atau mematikan sesuai setelan. */
    static Remote sync(AccessibilityService s, Remote current) {
        // Mode Masjid butuh server untuk halaman data, walau Remote HP dimatikan.
        boolean perlu = enabled(s) || Mode.saved(s) == Mode.MASJID;
        if (perlu && current == null) {
            try {
                Log.i(WatchService.TAG, "remote aktif di port " + PORT);
                return new Remote(s);
            } catch (IOException e) {
                Log.w(WatchService.TAG, "remote gagal", e);
                return null;
            }
        }
        if (!perlu && current != null) {
            current.stop();
            return null;
        }
        return current;
    }

    synchronized void stop() {
        server.stop();
        drop();
    }

    static String pin(Context c) {
        SharedPreferences p = Updater.prefs(c);
        String pin = p.getString("remotePin", null);
        if (pin == null) {
            pin = String.format(java.util.Locale.ROOT, "%06d", new SecureRandom().nextInt(1_000_000));
            p.edit().putString("remotePin", pin).commit();
        }
        return pin;
    }

    /** Alamat IPv4 lokal TV, atau null bila tidak tersambung. */
    static String address() {
        try {
            for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                for (InetAddress a : Collections.list(n.getInetAddresses())) {
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
                }
            }
        } catch (IOException ignored) { }
        return null;
    }

    private static byte[] page(Context c) throws IOException {
        try (InputStream in = c.getAssets().open("remote.html")) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] b = new byte[4096];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
            String html = new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
            return html.replace("__BAHASA__", Bahasa.kode(c)).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    // Kunci publik disimpan terpisah: di Android kunci privatnya tidak bisa dipakai menurunkannya.
    private static synchronized KeyPair key(Context c) throws IOException, GeneralSecurityException {
        File priv = new File(c.getFilesDir(), "adbkey");
        File pub = new File(c.getFilesDir(), "adbkey.pub");
        if (!priv.exists() || !pub.exists()) {
            KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
            g.initialize(2048);
            KeyPair k = g.generateKeyPair();
            Files.write(priv.toPath(), k.getPrivate().getEncoded());
            Files.write(pub.toPath(), k.getPublic().getEncoded());
        }
        KeyFactory factory = KeyFactory.getInstance("RSA");
        return new KeyPair(
                factory.generatePublic(new X509EncodedKeySpec(Files.readAllBytes(pub.toPath()))),
                factory.generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(priv.toPath()))));
    }
    /** Meminta izin debugging; TV menampilkan dialognya. Panggil di luar thread utama. */
    static boolean authorize(Context c) {
        try (AdbLink l = AdbLink.connect("127.0.0.1", 5555, key(c), true)) {
            return true;
        } catch (Exception e) {
            Log.w(WatchService.TAG, "izin tombol gagal", e);
            return false;
        }
    }

    /**
     * Menjalankan perintah pemulihan lewat ADB dalam satu sambungan; TV menampilkan dialog izin bila perlu.
     * Mengembalikan jumlah perintah yang gagal, atau -1 bila tidak bisa tersambung. Di luar thread utama.
     */
    static int jalankan(Context c, java.util.List<String> perintah) {
        try (AdbLink l = AdbLink.connect("127.0.0.1", 5555, key(c), true)) {
            int gagal = Pulihkan.jumlahGagal(l.jalankan(Pulihkan.skrip(perintah)));
            Log.i(WatchService.TAG, "pemulihan: " + perintah.size() + " perintah, gagal " + gagal);
            return gagal;
        } catch (Exception e) {
            Log.w(WatchService.TAG, "pemulihan gagal", e);
            return -1;
        }
    }

    private void drop() {
        try {
            if (link != null) link.close();
        } catch (IOException ignored) { }
        link = null;
    }

    private synchronized boolean inject(String line) {
        // Sekali coba ulang: sambungan lama bisa mati setelah TV tidur.
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                if (link == null) {
                    AdbLink l = AdbLink.connect("127.0.0.1", 5555, key(service), false);
                    try {
                        l.open("exec:CLASSPATH='" + service.getApplicationInfo().sourceDir
                                + "' exec app_process / " + Injector.class.getName());
                    } catch (IOException e) {
                        l.close();
                        throw e;
                    }
                    link = l;
                }
                link.write((line + "\n").getBytes(StandardCharsets.US_ASCII));
                return true;
            } catch (AdbLink.NotAuthorized e) {
                return false;
            } catch (Exception e) {
                Log.w(WatchService.TAG, "kirim tombol gagal", e);
                drop();
            }
        }
        return false;
    }

    
    @Override public String perform(String kind, String value) {
        if (!enabled(service)) return Bahasa.wrap(service).getString(R.string.remote_mati);
        switch (kind) {
            case "app":
                return launch(value);
            case "text":
                String typed = RemoteKeys.cleanText(value);
                if (typed == null) return Bahasa.wrap(service).getString(R.string.teks_ditolak);
                return inject("t " + Base64.encodeToString(typed.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP))
                        ? null : Bahasa.wrap(service).getString(R.string.belum_izin_tombol);
            default:
                Integer code = RemoteKeys.code(value);
                if (code == null) return Bahasa.wrap(service).getString(R.string.tombol_tak_dikenal);
                return inject("k " + code) || fallback(value, code) ? null : Bahasa.wrap(service).getString(R.string.belum_izin_tombol);
        }
    }

    // Tanpa izin debugging, sebagian tombol tetap bisa lewat API biasa.
    private boolean fallback(String name, int code) {
        AudioManager audio = (AudioManager) service.getSystemService(Context.AUDIO_SERVICE);
        switch (name) {
            case "back":
                return service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK);
            case "home":
                return service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME);
            case "volup":
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI);
                return true;
            case "voldown":
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
                return true;
            case "mute":
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI);
                return true;
            case "play":
            case "rew":
            case "ff":
                audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
                audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
                return true;
            default:
                return false;
        }
    }

    private String launch(String id) {
        if (id.equals("input")) {
            // Daftar sumber (HDMI, AV) milik sistem TV.
            for (Intent x : new Intent[] {
                    // Dipakai TV MediaTek/Xiaomi; dua yang lain tidak dikenal di sana.
                    new Intent("com.android.tv.action.VIEW_INPUTS"),
                    new Intent(Intent.ACTION_VIEW, android.media.tv.TvContract.buildChannelUri(0).buildUpon().path("passthrough").build()),
                    new Intent("android.settings.TV_INPUT_SETTINGS") }) {
                try {
                    service.startActivity(x.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    return null;
                } catch (android.content.ActivityNotFoundException | SecurityException ignored) {
                    // coba yang berikutnya
                }
            }
            return Bahasa.wrap(service).getString(R.string.tanpa_input);
        }
        String pkg = id.equals("youtube") ? "com.google.android.youtube.tv"
                : id.equals("netflix") ? "com.netflix.ninja"
                : id.equals("vidio") ? "com.vidio.android.tv" : null;
        Intent i = pkg == null ? null : service.getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
        if (i == null) return Bahasa.wrap(service).getString(R.string.belum_ada_aplikasi);
        service.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        return null;
    }
}
