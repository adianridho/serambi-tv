// Pola diadaptasi dari Afnon (egyjs and Afnon contributors, MIT). Lihat THIRD_PARTY.md.
package id.serambitv.azan;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Layar azan. Menutup sendiri saat suara selesai; Back menutup langsung. */
public class AdzanActivity extends Activity {
    private static final String[] ARAB = { "الفجر", "الظهر", "العصر", "المغرب", "العشاء" };

    private MediaPlayer player;
    private AudioFocusRequest focus;
    private Runnable restoreVolume;
    private boolean jeda;
    private final Suara suara = new Suara();

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Bahasa.wrap(base));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        String name = getIntent().getStringExtra("prayer");
        boolean imsak = "IMSAK".equals(name);
        String title = name == null ? getString(R.string.waktu_salat) : getString(R.string.waktu, imsak ? getString(R.string.imsak)
                : getResources().getStringArray(R.array.salat)[Schedule.Prayer.valueOf(name).ordinal()]);
        String pesan = imsak ? getString(R.string.selesai_sahur)
                : "MAGHRIB".equals(name) && getIntent().getBooleanExtra("ramadan", false) ? getString(R.string.selamat_berbuka) : "";
        View v = layar(name, title, pesan);
        setContentView(v);

        // Imsak hanya pengingat di layar, ditutup sendiri.
        if (imsak) {
            suara.tanda(this, "imsak", () -> { });
            v.postDelayed(this::finish, 30_000);
            return;
        }

        // Azan Maghrib dimatikan, tetapi tanda berbuka tetap dibunyikan.
        if (name != null && Sounds.OFF.equals(getSharedPreferences("azan", MODE_PRIVATE).getString("suara_" + name, ""))) {
            restoreVolume = Volume.apply(this, Volume.saved(this));
            suara.tanda(this, "berbuka", () -> { });
            v.postDelayed(this::finish, 30_000);
            return;
        }

        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        // Ada tayangan berbunyi: jeda dulu, lanjutkan setelah azan.
        jeda = am.isMusicActive();
        if (jeda) tombolMedia(am, android.view.KeyEvent.KEYCODE_MEDIA_PAUSE);
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs).build();
        am.requestAudioFocus(focus);

        player = null;
        java.io.File file = name == null ? null : Sounds.choose(MainActivity.soundRoot(this), Schedule.Prayer.valueOf(name),
                getSharedPreferences("azan", MODE_PRIVATE).getString("suara_" + name, ""));
        if (file != null) player = MediaPlayer.create(this, android.net.Uri.fromFile(file), null, attrs, am.generateAudioSessionId());
        Log.i(WatchService.TAG, "suara: " + (player != null ? file.getName() : "bawaan"));
        if (player == null) player = MediaPlayer.create(this, R.raw.adzan, attrs, am.generateAudioSessionId());
        if (player == null) {
            Log.w(WatchService.TAG, "suara azan tidak bisa diputar");
            return;
        }
        restoreVolume = Volume.apply(this, Volume.saved(this));
        player.setOnCompletionListener(p -> finish());
        // Saat Ramadan, tanda berbuka diucapkan dulu, lalu azan Maghrib.
        if ("MAGHRIB".equals(name) && getIntent().getBooleanExtra("ramadan", false))
            suara.tanda(this, "berbuka", () -> { if (!isDestroyed()) player.start(); });
        else player.start();
    }

    /** Digambar pada kanvas 1280x720: foto latar, nama waktu dalam Arab, jam masuknya, dan kota. */
    private View layar(String name, String judul, String pesan) {
        float k = getResources().getDisplayMetrics().widthPixels / 1280f;
        FrameLayout panggung = new FrameLayout(this);
        panggung.setBackgroundColor(Color.rgb(8, 40, 32));
        ImageView latar = new ImageView(this);
        latar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        panggung.addView(latar, new FrameLayout.LayoutParams(-1, -1));
        View teduh = new View(this);
        teduh.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] { Color.argb(175, 5, 22, 17), Color.argb(225, 8, 40, 32), Color.argb(250, 5, 22, 17) }));
        panggung.addView(teduh, new FrameLayout.LayoutParams(-1, -1));
        new Slide(this).tampil(latar, null);

        boolean imsak = "IMSAK".equals(name);
        LocalDateTime now = LocalDateTime.now(Negara.zona(this));
        Schedule jadwal = Schedule.parse(Updater.read(this));
        LocalTime[] t = imsak ? jadwal.extras(now.toLocalDate()) : jadwal.times(now.toLocalDate());
        String jam = name == null || t == null ? now.format(DateTimeFormatter.ofPattern("HH:mm"))
                : t[imsak ? 0 : Schedule.Prayer.valueOf(name).ordinal()].toString();
        int emas = Color.rgb(217, 180, 106), krem = Color.rgb(246, 241, 228);
        String arab = name == null ? "" : imsak ? "الإمساك" : ARAB[Schedule.Prayer.valueOf(name).ordinal()];

        tulis(panggung, k, arab, 70, 130, 100, emas, 700);
        tulis(panggung, k, judul, 212, 68, 50, krem, 400);
        tulis(panggung, k, jam, 292, 200, 180, krem, 200);
        tulis(panggung, k, pesan, 508, 56, 36, emas, 500);
        tulis(panggung, k, Negara.wilayah(Updater.prefs(this)), 580, 40, 28, krem, 300);
        tulis(panggung, k, getString(R.string.tutup_kembali), 660, 32, 20, Color.rgb(150, 160, 150), 300);
        return panggung;
    }

    private void tulis(FrameLayout panggung, float k, String isi, int top, int tinggi, int ukuran, int warna, int tebal) {
        TextView t = new TextView(this);
        t.setTypeface(getResources().getFont(R.font.outfit));
        t.setFontVariationSettings("'wght' " + tebal);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, ukuran * k);
        t.setTextColor(warna);
        t.setText(isi);
        t.setSingleLine(true);
        t.setIncludeFontPadding(false);
        t.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, Math.round(tinggi * k));
        lp.topMargin = Math.round(top * k);
        panggung.addView(t, lp);
    }

    // Tombol Home: azan dihentikan, tidak terus berbunyi di belakang.
    @Override protected void onUserLeaveHint() {
        jeda = false; // pemirsa pindah sendiri, jangan diputar lagi
        finish();
    }

    // TV dimatikan selagi azan.
    @Override protected void onStop() {
        super.onStop();
        if (!((android.os.PowerManager) getSystemService(POWER_SERVICE)).isInteractive()) finish();
    }

    @Override protected void onDestroy() {
        suara.stop();
        if (player != null) player.release();
        if (restoreVolume != null) restoreVolume.run();
        if (focus != null) ((AudioManager) getSystemService(AUDIO_SERVICE)).abandonAudioFocusRequest(focus);
        if (jeda && ((android.os.PowerManager) getSystemService(POWER_SERVICE)).isInteractive())
            tombolMedia((AudioManager) getSystemService(AUDIO_SERVICE), android.view.KeyEvent.KEYCODE_MEDIA_PLAY);
        super.onDestroy();
    }

    private static void tombolMedia(AudioManager am, int kode) {
        am.dispatchMediaKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, kode));
        am.dispatchMediaKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, kode));
    }
}
