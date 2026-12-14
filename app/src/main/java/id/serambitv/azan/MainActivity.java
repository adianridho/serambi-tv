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
    private Runnable restoreVolume;
    private File root;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = soundRoot(this);
        new File(root, "subuh").mkdirs();
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.rgb(8, 40, 32));
        // Tombolnya lebih banyak daripada tinggi layar, jadi bisa digulir.
        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(8, 40, 32));
        scroll.addView(box);
        setContentView(scroll);
        draw(-1);
    }

    static File soundRoot(android.content.Context c) {
        return new File(c.getExternalFilesDir(null), "adzan");
    }

    private void draw(int focused) {
        box.removeAllViews();
        TextView title = new TextView(this);
        title.setText("Serambi TV — Pengaturan azan");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        box.addView(title);
        Button place = button(Updater.prefs(this).getString("kabko", "").isEmpty()
                ? "Lokasi: belum dipilih" : "Lokasi: " + Updater.prefs(this).getString("kabko", ""));
        place.setOnClickListener(v -> pickProvince());
        if (focused < 0) place.requestFocus();
        TextView today = new TextView(this);
        today.setTextColor(Color.WHITE);
        today.setGravity(Gravity.CENTER);
        today.setText(todayText());
        box.addView(today);
        SharedPreferences prefs = getSharedPreferences("azan", MODE_PRIVATE);
        for (Schedule.Prayer p : Schedule.Prayer.values()) {
            File f = Sounds.choose(root, p, prefs.getString("suara_" + p, ""));
            String name = p.name().charAt(0) + p.name().substring(1).toLowerCase();
            Button b = button(name + ": " + (f == null ? "Bawaan (KLCC)" : Sounds.label(f.getName())));
            b.setOnClickListener(v -> pick(p, name));
            if (p.ordinal() == focused) b.requestFocus();
        }
        Button volume = button("Volume azan: " + Volume.label(Volume.saved(this)));
        volume.setOnClickListener(v -> pickVolume());
        if (focused == Schedule.Prayer.values().length) volume.requestFocus();
        Button hijri = button("Tanggal Hijriah: " + Hijri.label(java.time.LocalDate.now(
                Kemenag.zone(Updater.prefs(this).getString("prov", ""))), Hijri.saved(this)));
        hijri.setOnClickListener(v -> pickHijri());
        if (focused == Schedule.Prayer.values().length + 1) hijri.requestFocus();
        Button latar = button("Latar screensaver: " + Latar.label(Latar.saved(this)));
        latar.setOnClickListener(v -> pickLatar());
        if (focused == Schedule.Prayer.values().length + 2) latar.requestFocus();
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(text);
        box.addView(b, new LinearLayout.LayoutParams(
                (int) (520 * getResources().getDisplayMetrics().density),
                LinearLayout.LayoutParams.WRAP_CONTENT));
        return b;
    }

    private String todayText() {
        String prov = Updater.prefs(this).getString("prov", "");
        String day = java.time.LocalDate.now(Kemenag.zone(prov)).toString();
        for (String line : Updater.read(this).split("\n")) {
            String[] f = line.split(",");
            if (f.length >= 6 && f[0].equals(day)) {
                return "Hari ini  Subuh " + f[1] + "  Dzuhur " + f[2] + "  Ashar " + f[3]
                        + "  Maghrib " + f[4] + "  Isya " + f[5] + "\nSumber: Bimas Islam Kemenag";
            }
        }
        return prov.isEmpty() ? "Pilih lokasi agar azan berbunyi" : "Jadwal belum terunduh. Periksa internet.";
    }

    private interface Fetch { List<Kemenag.Item> run() throws Exception; }

    private void choose(String title, Fetch fetch, java.util.function.Consumer<Kemenag.Item> then) {
        new Thread(() -> {
            try {
                List<Kemenag.Item> items = fetch.run();
                String[] names = new String[items.size()];
                for (int i = 0; i < names.length; i++) names[i] = items.get(i).name;
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    new AlertDialog.Builder(this).setTitle(title)
                            .setItems(names, (d, i) -> then.accept(items.get(i))).show();
                });
            } catch (Exception e) {
                runOnUiThread(() -> toast("Tidak bisa menghubungi Bimas Islam"));
            }
        }).start();
    }

    private void pickProvince() {
        choose("Provinsi", Kemenag::provinces, p ->
                choose("Kabupaten/Kota", () -> Kemenag.cities(p.id), k -> save(p.name, k.name)));
    }

    private void save(String prov, String city) {
        Updater.prefs(this).edit().putString("prov", prov).putString("kabko", city).commit();
        Updater.file(this).delete();
        draw(-1);
        toast("Mengunduh jadwal...");
        new Thread(() -> {
            boolean ok = Updater.update(getApplicationContext());
            runOnUiThread(() -> {
                draw(-1);
                toast(ok ? "Jadwal tersimpan" : "Jadwal gagal diunduh");
            });
        }).start();
    }

    private void toast(String text) {
        android.widget.Toast.makeText(this, text, android.widget.Toast.LENGTH_LONG).show();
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

    private void pickVolume() {
        String[] labels = new String[Volume.CHOICES.length];
        int current = 0;
        for (int i = 0; i < labels.length; i++) {
            labels[i] = Volume.label(Volume.CHOICES[i]);
            if (Volume.CHOICES[i] == Volume.saved(this)) current = i;
        }
        final int[] sel = { current };
        new AlertDialog.Builder(this)
                .setTitle("Volume azan")
                .setSingleChoiceItems(labels, current, (d, i) -> {
                    sel[0] = i;
                    // Contoh bunyi pada volume yang dipilih.
                    play(null);
                    restoreVolume = Volume.apply(this, Volume.CHOICES[i]);
                })
                .setPositiveButton("Simpan", (d, w) ->
                        Updater.prefs(this).edit().putInt("volume", Volume.CHOICES[sel[0]]).apply())
                .setNegativeButton("Batal", null)
                .setOnDismissListener(d -> { stop(); draw(Schedule.Prayer.values().length); })
                .show();
    }

    private void pickHijri() {
        java.time.LocalDate today = java.time.LocalDate.now(Kemenag.zone(Updater.prefs(this).getString("prov", "")));
        String[] labels = new String[Hijri.CORRECTIONS.length];
        for (int i = 0; i < labels.length; i++) labels[i] = Hijri.label(today, Hijri.CORRECTIONS[i]);
        new AlertDialog.Builder(this)
                .setTitle("Tanggal Hijriah hari ini")
                .setSingleChoiceItems(labels, Hijri.saved(this) + 2, (d, i) -> {
                    Updater.prefs(this).edit().putInt("hijriah", Hijri.CORRECTIONS[i]).apply();
                    d.dismiss();
                })
                .setOnDismissListener(d -> draw(Schedule.Prayer.values().length + 1))
                .show();
    }

    private void pickLatar() {
        int current = java.util.Arrays.asList(Latar.IDS).indexOf(Latar.saved(this));
        new AlertDialog.Builder(this)
                .setTitle("Latar screensaver")
                .setSingleChoiceItems(Latar.LABELS, Math.max(0, current), (d, i) -> {
                    String id = Latar.IDS[i];
                    if (i > 0 && Latar.video(this, id) == null) toast("Videonya belum ada di TV");
                    else Updater.prefs(this).edit().putString("latar", id).apply();
                    d.dismiss();
                })
                .setOnDismissListener(d -> draw(Schedule.Prayer.values().length + 2))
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
        if (restoreVolume != null) restoreVolume.run();
        restoreVolume = null;
    }

    @Override protected void onStop() {
        stop();
        super.onStop();
    }
}
