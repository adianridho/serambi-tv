package id.serambitv.azan;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.List;

/** Pengaturan suara azan per waktu salat. */
public class MainActivity extends Activity {
    private MediaPlayer preview;
    private LinearLayout box;
    private File root;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = soundRoot(this);
        new File(root, "subuh").mkdirs();
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.rgb(8, 40, 32));
        setContentView(box);
        draw(0);
    }

    static File soundRoot(android.content.Context c) {
        return new File(c.getExternalFilesDir(null), "adzan");
    }

    private void draw(int focused) {
        box.removeAllViews();
        TextView title = new TextView(this);
        title.setText("Serambi TV — Suara azan");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        box.addView(title);
        SharedPreferences prefs = getSharedPreferences("azan", MODE_PRIVATE);
        for (Schedule.Prayer p : Schedule.Prayer.values()) {
            File f = Sounds.choose(root, p, prefs.getString("suara_" + p, ""));
            String name = p.name().charAt(0) + p.name().substring(1).toLowerCase();
            Button b = new Button(this);
            b.setAllCaps(false);
            b.setText(name + ": " + (f == null ? "Bawaan (KLCC)" : Sounds.label(f.getName())));
            b.setOnClickListener(v -> pick(p, name));
            box.addView(b, new LinearLayout.LayoutParams(
                    (int) (520 * getResources().getDisplayMetrics().density),
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            if (p.ordinal() == focused) b.requestFocus();
        }
    }

    private void pick(Schedule.Prayer p, String name) {
        SharedPreferences prefs = getSharedPreferences("azan", MODE_PRIVATE);
        File dir = Sounds.dir(root, p);
        List<String> files = Sounds.list(dir);
        String[] labels = new String[files.size() + 1];
        labels[0] = "Bawaan (KLCC)";
        for (int i = 0; i < files.size(); i++) labels[i + 1] = Sounds.label(files.get(i));
        File now = Sounds.choose(root, p, prefs.getString("suara_" + p, ""));
        final int[] sel = { now == null ? 0 : files.indexOf(now.getName()) + 1 };

        new AlertDialog.Builder(this)
                .setTitle("Azan " + name)
                .setSingleChoiceItems(labels, sel[0], (d, i) -> {
                    sel[0] = i;
                    play(i == 0 ? null : new File(dir, files.get(i - 1)));
                })
                .setPositiveButton("Simpan", (d, w) -> prefs.edit().putString("suara_" + p,
                        sel[0] == 0 ? Sounds.BUILT_IN : files.get(sel[0] - 1)).apply())
                .setNegativeButton("Batal", null)
                .setOnDismissListener(d -> { stop(); draw(p.ordinal()); })
                .show();
    }

    private void play(File f) {
        stop();
        preview = f == null ? MediaPlayer.create(this, R.raw.adzan) : MediaPlayer.create(this, Uri.fromFile(f));
        if (preview != null) preview.start();
    }

    private void stop() {
        if (preview != null) preview.release();
        preview = null;
    }

    @Override protected void onStop() {
        stop();
        super.onStop();
    }
}
