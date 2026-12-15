// Pola diadaptasi dari Afnon (egyjs and Afnon contributors, MIT). Lihat THIRD_PARTY.md.
package id.serambitv.azan;

import android.app.Activity;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

/** Layar azan. Menutup sendiri saat suara selesai; Back menutup langsung. */
public class AdzanActivity extends Activity {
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
        TextView v = new TextView(this);
        v.setGravity(Gravity.CENTER);
        v.setBackgroundColor(Color.rgb(8, 40, 32));
        v.setTextColor(Color.WHITE);
        v.setTextSize(48);
        String name = getIntent().getStringExtra("prayer");
        boolean imsak = "IMSAK".equals(name);
        String title = name == null ? getString(R.string.waktu_salat) : getString(R.string.waktu, imsak ? getString(R.string.imsak)
                : getResources().getStringArray(R.array.salat)[Schedule.Prayer.valueOf(name).ordinal()]);
        if (imsak) title += "\n" + getString(R.string.selesai_sahur);
        else if ("MAGHRIB".equals(name) && getIntent().getBooleanExtra("ramadan", false))
            title = getString(R.string.selamat_berbuka) + "\n" + title;
        v.setText(title);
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
