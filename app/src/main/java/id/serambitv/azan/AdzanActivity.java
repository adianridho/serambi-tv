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

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        TextView v = new TextView(this);
        v.setGravity(Gravity.CENTER);
        v.setBackgroundColor(Color.rgb(8, 40, 32));
        v.setTextColor(Color.WHITE);
        v.setTextSize(48);
        String name = getIntent().getStringExtra("prayer");
        v.setText("Waktu " + (name == null ? "salat" : name.charAt(0) + name.substring(1).toLowerCase()));
        setContentView(v);

        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(attrs).build();
        am.requestAudioFocus(focus);

        player = MediaPlayer.create(this, R.raw.adzan, attrs, am.generateAudioSessionId());
        if (player == null) {
            Log.w(WatchService.TAG, "suara azan tidak bisa diputar");
            return;
        }
        player.setOnCompletionListener(p -> finish());
        player.start();
    }

    @Override protected void onDestroy() {
        if (player != null) player.release();
        if (focus != null) ((AudioManager) getSystemService(AUDIO_SERVICE)).abandonAudioFocusRequest(focus);
        super.onDestroy();
    }
}
