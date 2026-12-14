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

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Bahasa.wrap(base));
    }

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
        title.setText(R.string.judul_azan);
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        title.setGravity(Gravity.CENTER);
        box.addView(title);
        if (!serviceOn()) {
            Button fix = button(getString(R.string.peringatan_layanan));
            fix.setTextColor(Color.rgb(255, 196, 107));
            fix.setOnClickListener(v -> startActivity(new android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        }
        Button place = button(Updater.prefs(this).getString("kabko", "").isEmpty()
                ? getString(R.string.lokasi_kosong) : getString(R.string.lokasi, Updater.prefs(this).getString("kabko", "")));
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
            String name = getResources().getStringArray(R.array.salat)[p.ordinal()];
            Button b = button(getString(R.string.baris_suara, name, f == null ? getString(R.string.bawaan) : Sounds.label(f.getName())));
            b.setOnClickListener(v -> pick(p, name));
            if (p.ordinal() == focused) b.requestFocus();
        }
        Button volume = button(getString(R.string.volume_isi, Volume.label(this, Volume.saved(this))));
        volume.setOnClickListener(v -> pickVolume());
        if (focused == Schedule.Prayer.values().length) volume.requestFocus();
        Button hijri = button(getString(R.string.hijriah_isi, Hijri.label(java.time.LocalDate.now(
                Kemenag.zone(Updater.prefs(this).getString("prov", ""))), Hijri.saved(this), bulan())));
        hijri.setOnClickListener(v -> pickHijri());
        if (focused == Schedule.Prayer.values().length + 1) hijri.requestFocus();
        Button latar = button(getString(R.string.latar_isi, Latar.label(this, Latar.saved(this))));
        latar.setOnClickListener(v -> pickLatar());
        if (focused == Schedule.Prayer.values().length + 2) latar.requestFocus();
        Button remote = button(getString(Remote.enabled(this) ? R.string.remote_aktif : R.string.remote_mati));
        remote.setOnClickListener(v -> pickRemote());
        if (focused == Schedule.Prayer.values().length + 3) remote.requestFocus();
    }

    private boolean serviceOn() {
        String on = android.provider.Settings.Secure.getString(getContentResolver(),
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return on != null && on.contains(getPackageName() + "/");
    }

    // Kembali dari Aksesibilitas: peringatan digambar ulang.
    @Override protected void onRestart() {
        super.onRestart();
        draw(-1);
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
                String[] salat = getResources().getStringArray(R.array.salat);
                return getString(R.string.hari_ini, salat[0], f[1], salat[1], f[2], salat[2], f[3], salat[3], f[4], salat[4], f[5]);
            }
        }
        return getString(prov.isEmpty() ? R.string.pilih_lokasi : R.string.jadwal_belum);
    }

    private interface Fetch { List<Kemenag.Item> run() throws Exception; }

    private String[] bulan() {
        return getResources().getStringArray(R.array.bulan_hijriah);
    }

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
                runOnUiThread(() -> toast(getString(R.string.gagal_bimas)));
            }
        }).start();
    }

    private void pickProvince() {
        choose(getString(R.string.provinsi), Kemenag::provinces, p ->
                choose(getString(R.string.kota), () -> Kemenag.cities(p.id), k -> save(p.name, k.name)));
    }

    private void save(String prov, String city) {
        Updater.prefs(this).edit().putString("prov", prov).putString("kabko", city).commit();
        Updater.file(this).delete();
        draw(-1);
        toast(getString(R.string.mengunduh));
        new Thread(() -> {
            boolean ok = Updater.update(getApplicationContext());
            runOnUiThread(() -> {
                draw(-1);
                toast(getString(ok ? R.string.tersimpan : R.string.gagal_unduh));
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
        labels[0] = getString(R.string.bawaan);
        for (int i = 0; i < files.size(); i++) labels[i + 1] = Sounds.label(files.get(i));
        File now = Sounds.choose(root, p, prefs.getString("suara_" + p, ""));
        final int[] sel = { now == null ? 0 : files.indexOf(now.getName()) + 1 };

        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.azan_nama, name))
                .setSingleChoiceItems(labels, sel[0], (d, i) -> {
                    sel[0] = i;
                    play(i == 0 ? null : new File(dir, files.get(i - 1)));
                })
                .setPositiveButton(R.string.simpan, (d, w) -> prefs.edit().putString("suara_" + p,
                        sel[0] == 0 ? Sounds.BUILT_IN : files.get(sel[0] - 1)).apply())
                .setNegativeButton(R.string.batal, null)
                .setOnDismissListener(d -> { stop(); draw(p.ordinal()); })
                .show();
    }

    private void pickVolume() {
        String[] labels = new String[Volume.CHOICES.length];
        int current = 0;
        for (int i = 0; i < labels.length; i++) {
            labels[i] = Volume.label(this, Volume.CHOICES[i]);
            if (Volume.CHOICES[i] == Volume.saved(this)) current = i;
        }
        final int[] sel = { current };
        new AlertDialog.Builder(this)
                .setTitle(R.string.volume_azan)
                .setSingleChoiceItems(labels, current, (d, i) -> {
                    sel[0] = i;
                    // Contoh bunyi pada volume yang dipilih.
                    play(null);
                    restoreVolume = Volume.apply(this, Volume.CHOICES[i]);
                })
                .setPositiveButton(R.string.simpan, (d, w) ->
                        Updater.prefs(this).edit().putInt("volume", Volume.CHOICES[sel[0]]).apply())
                .setNegativeButton(R.string.batal, null)
                .setOnDismissListener(d -> { stop(); draw(Schedule.Prayer.values().length); })
                .show();
    }

    private void pickHijri() {
        java.time.LocalDate today = java.time.LocalDate.now(Kemenag.zone(Updater.prefs(this).getString("prov", "")));
        String[] labels = new String[Hijri.CORRECTIONS.length];
        for (int i = 0; i < labels.length; i++) labels[i] = Hijri.label(today, Hijri.CORRECTIONS[i], bulan());
        new AlertDialog.Builder(this)
                .setTitle(R.string.hijriah_judul)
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
                .setTitle(R.string.latar_judul)
                .setSingleChoiceItems(R.array.latar_pilihan, Math.max(0, current), (d, i) -> {
                    String id = Latar.IDS[i];
                    if (i > 0 && Latar.video(this, id) == null) toast(getString(R.string.video_tidak_ada));
                    else Updater.prefs(this).edit().putString("latar", id).apply();
                    d.dismiss();
                })
                .setOnDismissListener(d -> draw(Schedule.Prayer.values().length + 2))
                .show();
    }

    private void pickRemote() {
        boolean on = Remote.enabled(this);
        String ip = Remote.address();
        String message = !on ? getString(R.string.remote_penjelasan) : getString(R.string.remote_buka,
                ip == null ? getString(R.string.tanpa_jaringan) : "http://" + ip + ":" + Remote.PORT, Remote.pin(this));
        AlertDialog.Builder b = new AlertDialog.Builder(this)
                .setTitle(R.string.remote_judul)
                .setMessage(message)
                .setPositiveButton(on ? R.string.matikan : R.string.aktifkan, (d, i) -> {
                    Updater.prefs(this).edit().putBoolean("remote", !on).commit();
                    draw(Schedule.Prayer.values().length + 3);
                    if (!on) pickRemote();
                })
                .setNegativeButton(R.string.tutup, null);
        if (on) b.setNeutralButton(R.string.izinkan_tombol, (d, i) -> {
            toast(getString(R.string.menunggu_izin));
            android.content.Context app = getApplicationContext();
            new Thread(() -> {
                boolean ok = Remote.authorize(app);
                runOnUiThread(() -> toast(getString(ok ? R.string.tombol_diizinkan : R.string.belum_diizinkan)));
            }).start();
        });
        b.show();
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
