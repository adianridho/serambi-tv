package id.serambitv.azan;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.View;
import android.view.KeyEvent;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.List;

/** Layar pengaturan: pilih baris, lalu kiri atau kanan untuk mengganti nilainya. */
public class MainActivity extends Activity {
    private static final int LATAR_LAYAR = Color.rgb(15, 42, 34);
    private static final int ISI_BARIS = Color.rgb(22, 56, 46);
    private static final int EMAS = Color.rgb(218, 180, 106);
    private static final int TEKS = Color.rgb(246, 241, 228);

    private static final String[] LEMBAGA = { "ID", "NU", "MD" };
    private static final String[] BAHASA = { "id", "ms", "en" };
    private static final String[] NAMA_BAHASA = { "Indonesia", "Melayu", "English" };

    private MediaPlayer preview;
    private Baris bunyi;
    private Runnable restoreVolume;
    private final Suara suara = new Suara();
    private File root;
    private final java.util.Map<Baris, TextView> nilai = new java.util.EnumMap<>(Baris.class);
    private TextView hariIni;
    private Baris fokus;
    /** Halaman yang terbuka (null: halaman depan) dan halaman yang terakhir disorot. */
    private Kelompok halaman, asal;

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Bahasa.wrap(base));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = soundRoot(this);
        siapkanFolder(this);
        if (state != null && state.getString("fokus") != null) fokus = Baris.valueOf(state.getString("fokus"));
        if (state != null && state.getString("halaman") != null) halaman = Kelompok.valueOf(state.getString("halaman"));
        boolean kota = state == null && getIntent().getBooleanExtra("kota", false);
        if (kota) fokus = Baris.LOKASI;
        draw();
        // Dibuka dari ajakan di beranda: langsung ke daftar kota.
        if (kota) pilihWilayah();
    }

    private void pilihMode() {
        startActivity(new android.content.Intent(this, PilihModeActivity.class));
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (fokus != null) state.putString("fokus", fokus.name());
        if (halaman != null) state.putString("halaman", halaman.name());
    }

    /** Folder harus dibuat aplikasi sendiri: yang dibuat lewat adb tidak bisa dibacanya. */
    static void siapkanFolder(android.content.Context c) {
        for (File f : new File[] { soundRoot(c), new File(soundRoot(c), "subuh"),
                new File(c.getExternalFilesDir(null), "album"), new File(c.getExternalFilesDir(null), "video") }) siapkan(f);
    }

    /** Folder sisa pemasangan lama bisa bukan milik aplikasi lagi; disingkirkan, lalu dibuat baru. */
    static void siapkan(File f) {
        if (f.isDirectory() && !f.canWrite()) f.renameTo(new File(f.getParentFile(), f.getName() + "-lama-" + System.currentTimeMillis()));
        f.mkdirs();
    }

    static File soundRoot(android.content.Context c) {
        return new File(c.getExternalFilesDir(null), "adzan");
    }

    private void draw() {
        nilai.clear();
        hariIni = null;
        Mode mode = Mode.saved(this);
        boolean ibadah = mode != Mode.UMUM;
        List<Baris> semua = Baris.untuk(mode, Negara.saved(Updater.prefs(this)));
        List<Kelompok> kelompok = Kelompok.untuk(mode, semua);
        // Mode bisa baru diganti: halaman yang tidak ada di mode ini ditutup.
        if (!kelompok.contains(halaman)) halaman = null;
        List<Baris> daftar = kelompok.isEmpty() ? semua : Kelompok.isi(semua, halaman);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(48), dp(16), dp(48), dp(12));
        TextView judul = teks(28, EMAS);
        judul.setText(halaman != null ? namaKelompok(halaman) : mode == null ? getString(R.string.judul_awal) : getString(R.string.judul_pengaturan, namaMode(mode)));
        page.addView(judul);
        TextView petunjuk = teks(15, TEKS);
        petunjuk.setText(halaman != null ? R.string.petunjuk_halaman : kelompok.isEmpty() ? R.string.petunjuk : R.string.petunjuk_depan);
        petunjuk.setPadding(0, dp(2), 0, dp(6));
        page.addView(petunjuk);

        // Di atas daftar supaya tetap terlihat tanpa menggulir.
        if (halaman == Kelompok.AZAN) {
            TextView contoh = teks(15, Color.LTGRAY);
            contoh.setText(R.string.petunjuk_azan);
            contoh.setPadding(0, 0, 0, dp(6));
            page.addView(contoh);
        }
        if (ibadah && halaman == null) {
            hariIni = teks(14, Color.LTGRAY);
            hariIni.setPadding(0, dp(2), 0, dp(6));
            page.addView(hariIni);
        }

        View peringatan = null;
        if (Baris.perluLayanan(mode, serviceOn(), Remote.enabled(this))) {
            Button fix = new Button(this);
            fix.setAllCaps(false);
            fix.setText(ibadah ? R.string.peringatan_layanan : R.string.peringatan_remote);
            fix.setTextColor(Color.rgb(255, 196, 107));
            Huruf.pakai(fix, 500);
            fix.setId(View.generateViewId());
            fix.setOnClickListener(v -> startActivity(new android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));
            page.addView(fix);
            peringatan = fix;
        }

        // Satu kolom: kiri dan kanan hanya untuk mengganti nilai, bukan pindah kolom.
        LinearLayout kolom = new LinearLayout(this);
        kolom.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams tengah = new LinearLayout.LayoutParams(dp(720), -2);
        tengah.gravity = Gravity.CENTER_HORIZONTAL;
        page.addView(kolom, tengah);
        List<View> urutan = new java.util.ArrayList<>();
        View awal = null;
        for (Baris b : daftar) {
            View v = baris(b);
            // Jarak kecil memisahkan satu waktu salat dari yang berikutnya.
            if (halaman == Kelompok.WAKTU && !urutan.isEmpty() && (b == Baris.JUMAT_MENIT || jenisWaktu(b) == 0))
                ((LinearLayout.LayoutParams) v.getLayoutParams()).topMargin = dp(14);
            kolom.addView(v);
            urutan.add(v);
            if (b == fokus) awal = v;
        }
        if (halaman == null) for (Kelompok k : kelompok) {
            View v = barisKelompok(k);
            kolom.addView(v);
            urutan.add(v);
            if (k == asal) awal = v;
        }

        // Kiri dan kanan dipakai untuk nilai, jadi atas dan bawah melewati semua baris berurutan.
        for (int i = 0; i < urutan.size(); i++) {
            View v = urutan.get(i), atas = i > 0 ? urutan.get(i - 1) : peringatan;
            if (atas != null) v.setNextFocusUpId(atas.getId());
            v.setNextFocusDownId(i + 1 < urutan.size() ? urutan.get(i + 1).getId() : v.getId());
        }
        if (peringatan != null) peringatan.setNextFocusDownId(urutan.get(0).getId());

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(LATAR_LAYAR);
        scroll.addView(page);
        setContentView(scroll);
        segar();
        View sorotan = awal == null ? urutan.get(0) : awal;
        sorotan.requestFocus();
        sorotan.post(sorotan::requestFocus);
    }

    private String namaKelompok(Kelompok k) {
        return getResources().getStringArray(R.array.kelompok)[k.ordinal()];
    }

    /** Baris yang membuka halaman lain dengan OK atau kanan. */
    private View barisKelompok(Kelompok k) {
        LinearLayout v = kotakBaris(namaKelompok(k));
        ((TextView) v.getChildAt(1)).setText("\u25b6");
        v.setOnFocusChangeListener((view, ada) -> {
            sorot(v, ada);
            if (ada) {
                fokus = null;
                asal = k;
            }
        });
        v.setOnKeyListener((view, kode, e) -> {
            if (kode != KeyEvent.KEYCODE_DPAD_LEFT && kode != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
            if (e.getAction() == KeyEvent.ACTION_DOWN && kode == KeyEvent.KEYCODE_DPAD_RIGHT) masuk(k);
            return true;
        });
        v.setOnClickListener(view -> masuk(k));
        return v;
    }

    private void masuk(Kelompok k) {
        halaman = k;
        fokus = null;
        draw();
    }

    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() {
        if (halaman == null) {
            super.onBackPressed();
            return;
        }
        stop();
        asal = halaman;
        halaman = null;
        fokus = null;
        draw();
    }

    private LinearLayout kotakBaris(String nama) {
        LinearLayout v = new LinearLayout(this);
        v.setId(View.generateViewId());
        v.setFocusable(true);
        v.setDefaultFocusHighlightEnabled(false); // sorotan digambar sendiri
        v.setClickable(true);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setPadding(dp(16), dp(3), dp(16), dp(3));
        v.setMinimumHeight(dp(38));
        TextView label = teks(18, TEKS), isi = teks(18, TEKS);
        label.setText(nama);
        isi.setGravity(Gravity.END);
        Huruf.pakai(isi, 600);
        v.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        v.addView(isi);
        isi.setMaxWidth(dp(400));
        sorot(v, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(2), 0, dp(2));
        v.setLayoutParams(lp);
        return v;
    }

    private View baris(Baris b) {
        LinearLayout v = kotakBaris(label(b));
        v.setOnFocusChangeListener((view, ada) -> {
            sorot(v, ada);
            if (ada) fokus = b;
            // Contoh bunyi berhenti saat barisnya ditinggalkan.
            else if (bunyi == b) stop();
        });
        v.setOnKeyListener((view, kode, e) -> {
            if (kode != KeyEvent.KEYCODE_DPAD_LEFT && kode != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
            if (e.getAction() == KeyEvent.ACTION_DOWN) ganti(b, kode == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
            return true;
        });
        v.setOnClickListener(view -> tekan(b));
        nilai.put(b, (TextView) v.getChildAt(1));
        return v;
    }

    private void sorot(LinearLayout v, boolean ada) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(ada ? EMAS : ISI_BARIS);
        g.setStroke(dp(1), EMAS);
        g.setCornerRadius(dp(10));
        v.setBackground(g);
        for (int i = 0; i < v.getChildCount(); i++) ((TextView) v.getChildAt(i)).setTextColor(ada ? LATAR_LAYAR : TEKS);
    }

    private TextView teks(int size, int color) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setTextColor(color);
        Huruf.pakai(t, 400);
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private String namaMode(Mode m) {
        return getString(m == Mode.UMUM ? R.string.mode_umum : m == Mode.MUSLIM ? R.string.mode_muslim : R.string.mode_masjid);
    }

    private static Schedule.Prayer salat(Baris b) {
        return b.compareTo(Baris.AZAN_SUBUH) < 0 || b.compareTo(Baris.AZAN_ISYA) > 0
                ? null : Schedule.Prayer.values()[b.ordinal() - Baris.AZAN_SUBUH.ordinal()];
    }

    private static Schedule.Prayer waktu(Baris b) {
        return b.compareTo(Baris.MUNDUR_SUBUH) < 0 || b.compareTo(Baris.SALAT_ISYA) > 0
                ? null : Schedule.Prayer.values()[(b.ordinal() - Baris.MUNDUR_SUBUH.ordinal()) / 3];
    }

    /** 0 hitung mundur azan, 1 iqomah, 2 lama salat. */
    private static int jenisWaktu(Baris b) {
        return (b.ordinal() - Baris.MUNDUR_SUBUH.ordinal()) % 3;
    }

    private int menitWaktu(Baris b) {
        MasjidJadwal.Atur a = MasjidSimpan.atur(this);
        Schedule.Prayer w = waktu(b);
        return jenisWaktu(b) == 0 ? a.azan(w) : jenisWaktu(b) == 1 ? a.iqomah(w) : a.salat(w);
    }

    private String label(Baris b) {
        Schedule.Prayer p = salat(b);
        if (p != null) return getString(R.string.azan_nama, getResources().getStringArray(R.array.salat)[p.ordinal()]);
        Schedule.Prayer w = waktu(b);
        if (w != null) return getString(new int[] { R.string.mundur_azan_nama, R.string.iqomah_nama, R.string.salat_nama }[jenisWaktu(b)],
                getResources().getStringArray(R.array.salat)[w.ordinal()]);
        switch (b) {
            case MODE: return getString(R.string.baris_mode);
            case BAHASA: return getString(R.string.baris_bahasa);
            case SAPAAN: return getString(R.string.baris_sapaan);
            case NEGARA: return getString(R.string.baris_negara);
            case LOKASI: return getString(R.string.baris_lokasi);
            case VOLUME: return getString(R.string.volume_azan);
            case LEMBAGA: return getString(R.string.baris_lembaga);
            case HIJRIAH: return getString(R.string.baris_hijriah);
            case PENGINGAT: return getString(R.string.baris_pengingat);
            case TANDA: return getString(R.string.baris_tanda);
            case UCAPAN: return getString(R.string.baris_ucapan);
            case GANTI_FOTO: return getString(R.string.baris_ganti_foto);
            case SCREENSAVER: return getString(R.string.baris_screensaver);
            case TATA_LETAK: return getString(R.string.baris_tata_letak);
            case TEMA: return getString(R.string.baris_tema);
            case JUMAT_MENIT: return getString(R.string.baris_jumat_menit);
            case TAMPIL_KAS: return getString(R.string.baris_tampil_kas);
            case TAMPIL_INFAK: return getString(R.string.baris_tampil_infak);
            case DATA_HP: return getString(R.string.baris_data_hp);
            case BERANDA: return getString(R.string.baris_beranda);
            case LATAR: return getString(R.string.baris_latar);
            case PEMBARUAN: return getString(R.string.baris_pembaruan);
            case PULIHKAN: return getString(R.string.baris_pulihkan);
            default: return getString(R.string.remote_judul);
        }
    }

    private String isi(Baris b) {
        Schedule.Prayer p = salat(b);
        if (p != null) {
            if (Sounds.OFF.equals(Updater.prefs(this).getString("suara_" + p, ""))) return panah(getString(R.string.azan_mati));
            File f = Sounds.choose(root, p, Updater.prefs(this).getString("suara_" + p, ""));
            return panah(f == null ? getString(R.string.bawaan) : Sounds.label(f.getName()));
        }
        Schedule.Prayer w = waktu(b);
        if (w != null) return menit(menitWaktu(b));
        switch (b) {
            case SAPAAN: {
                String s = Updater.prefs(this).getString("sapaan", "").trim();
                return s.isEmpty() ? getString(R.string.sapaan_otomatis) : s;
            }
            case MODE: {
                Mode m = Mode.saved(this);
                return m == null ? getString(R.string.belum_dipilih) : namaMode(m);
            }
            case BAHASA: return panah(NAMA_BAHASA[java.util.Arrays.asList(BAHASA).indexOf(Bahasa.kode(this))]);
            case NEGARA: return panah(Negara.saved(Updater.prefs(this)).nama);
            case LOKASI: {
                String kota = Negara.wilayah(Updater.prefs(this));
                return kota.isEmpty() ? getString(R.string.belum_dipilih) : kota;
            }
            case VOLUME: return panah(Volume.label(this, Volume.saved(this)));
            case LEMBAGA: return panah(getString(new int[] { R.string.lembaga_pemerintah, R.string.lembaga_nu, R.string.lembaga_md }[
                    java.util.Arrays.asList(LEMBAGA).indexOf(Hijri.lembaga(Updater.prefs(this)))]));
            case HIJRIAH: return panah(Hijri.label(hariIniDiKota(), Hijri.saved(this), bulan()));
            case LATAR: return panah(Latar.label(this, Latar.saved(this)));
            case PENGINGAT: {
                int n = Updater.prefs(this).getInt("pengingat", Pengingat.BAWAAN);
                return panah(n == 0 ? getString(R.string.padam) : getString(R.string.menit, n));
            }
            case TANDA: return panah(getString(Updater.prefs(this).getBoolean("tanda", true) ? R.string.bel : R.string.senyap));
            case UCAPAN: return panah(getString(Updater.prefs(this).getBoolean("ucapan", true) ? R.string.nyala : R.string.padam));
            case TATA_LETAK: return panah(getString(Updater.prefs(this).getBoolean("kolom", false)
                    ? R.string.letak_kolom : R.string.letak_klasik));
            case TEMA: return panah(getString(Updater.prefs(this).getBoolean("terang", false) ? R.string.tema_terang : R.string.tema_gelap));
            case JUMAT_MENIT: return menit(MasjidSimpan.atur(this).jumat);
            case BERANDA: return panah(getString(Updater.prefs(this).getBoolean("beranda", true) ? R.string.nyala : R.string.padam));
            case TAMPIL_KAS: return saklar("tampil_kas");
            case TAMPIL_INFAK: return saklar("tampil_infak");
            case DATA_HP: return getString(R.string.buka_petunjuk);
            case GANTI_FOTO: {
                return panah(getString(R.string.detik, Latar.detik(this)));
            }
            case SCREENSAVER: return panah(getString(R.string.menit, menitDiam()));
            case PEMBARUAN: {
                Pembaruan u = Pasang.tersimpan(this);
                return Pasang.lebihBaru(this, u) ? getString(R.string.versi_ada, u.versiNama) : Pasang.versi(this);
            }
            case PULIHKAN: return getString(R.string.buka_petunjuk);
            default: return getString(Remote.enabled(this) ? R.string.nyala : R.string.padam);
        }
    }

    private static String panah(String s) {
        return "\u25c0  " + s + "  \u25b6";
    }

    private java.time.LocalDate hariIniDiKota() {
        return java.time.LocalDate.now(Negara.zona(this));
    }

    private void segar() {
        for (java.util.Map.Entry<Baris, TextView> e : nilai.entrySet()) e.getValue().setText(isi(e.getKey()));
        if (hariIni != null) hariIni.setText(todayText());
    }

    private void ganti(Baris b, int arah) {
        SharedPreferences prefs = Updater.prefs(this);
        Schedule.Prayer p = salat(b);
        if (p != null) {
            File dir = Sounds.dir(root, p);
            List<String> pilihan = new java.util.ArrayList<>();
            pilihan.add(Sounds.BUILT_IN);
            pilihan.addAll(Sounds.list(dir));
            pilihan.add(Sounds.OFF);
            String simpan = prefs.getString("suara_" + p, "");
            File kini = Sounds.choose(root, p, simpan);
            int letak = Sounds.OFF.equals(simpan) ? pilihan.size() - 1 : kini == null ? 0 : pilihan.indexOf(kini.getName());
            int i = Baris.geser(letak, arah, pilihan.size());
            prefs.edit().putString("suara_" + p, pilihan.get(i)).apply();
            if (Sounds.OFF.equals(pilihan.get(i))) stop();
            else {
                play(i == 0 ? null : new File(dir, pilihan.get(i)));
                bunyi = b;
            }
        } else if (b == Baris.NEGARA) {
            Negara[] n = Negara.values();
            Negara baru = n[Baris.geser(Negara.saved(prefs).ordinal(), arah, n.length)];
            // Koreksi manual milik kalender lama tidak ikut pindah.
            prefs.edit().putString("negara", baru.name()).remove("hijriah").remove("hijriah_repo").commit();
            fokus = b;
            draw();
            muatUlang();
            return;
        } else if (b == Baris.BAHASA) {
            int i = Baris.geser(java.util.Arrays.asList(BAHASA).indexOf(Bahasa.kode(this)), arah, BAHASA.length);
            prefs.edit().putString("bahasa", BAHASA[i]).commit();
            recreate();
            return;
        } else if (b == Baris.VOLUME) {
            int baru = Volume.geser(Volume.saved(this), arah);
            prefs.edit().putInt("volume", baru).apply();
            // Contoh bunyi pada volume yang dipilih.
            play(null);
            restoreVolume = Volume.apply(this, baru);
            bunyi = b;
        } else if (b == Baris.LEMBAGA) {
            boolean dariMd = "MD".equals(Hijri.lembaga(prefs));
            int i = Baris.geser(java.util.Arrays.asList(LEMBAGA).indexOf(Hijri.lembaga(prefs)), arah, LEMBAGA.length);
            prefs.edit().putString("lembaga", LEMBAGA[i]).remove("hijriah").remove("hijriah_repo").commit();
            segar();
            // Hanya Muhammadiyah yang jadwal salatnya berbeda. Jadwal lama dipertahankan sampai yang baru tiba.
            if (dariMd || "MD".equals(LEMBAGA[i])) unduhUlang();
            return;
        } else if (b == Baris.HIJRIAH) {
            int i = Baris.geser(Hijri.saved(this).koreksi + 2, arah, Hijri.CORRECTIONS.length);
            prefs.edit().putInt("hijriah", Hijri.CORRECTIONS[i]).apply();
        } else if (b == Baris.LATAR) {
            // Video hanya ditawarkan bila berkasnya ada di TV.
            List<String> ada = new java.util.ArrayList<>();
            for (String id : Latar.pilihan(Mode.saved(this)))
                if (!"api air akuarium".contains(id) || Latar.video(this, id) != null) ada.add(id);
            String baru = ada.get(Baris.geser(Math.max(0, ada.indexOf(Latar.saved(this))), arah, ada.size()));
            prefs.edit().putString("latar", baru).apply();
            if ("album".equals(baru)) toast(getString(R.string.album_petunjuk));
        } else if (b == Baris.PENGINGAT) {
            int kini = prefs.getInt("pengingat", Pengingat.BAWAAN);
            prefs.edit().putInt("pengingat", Baris.langkah(kini, arah, 0, Pengingat.MAKS)).apply();
        } else if (waktu(b) != null) {
            Schedule.Prayer w = waktu(b);
            String[] kunci = { "hitung_azan_", "iqomah_", "salat_" };
            int[][] batas = { MasjidSimpan.BATAS_AZAN, MasjidSimpan.BATAS_IQOMAH, MasjidSimpan.BATAS_SALAT };
            putar(kunci[jenisWaktu(b)] + w, batas[jenisWaktu(b)], menitWaktu(b), arah);
        } else if (b == Baris.SAPAAN) {
            return;
        } else if (b == Baris.TATA_LETAK || b == Baris.TEMA) {
            String kunci = b == Baris.TATA_LETAK ? "kolom" : "terang";
            prefs.edit().putBoolean(kunci, !prefs.getBoolean(kunci, false)).apply();
        } else if (b == Baris.JUMAT_MENIT) {
            putar("jumat_menit", MasjidSimpan.BATAS_JUMAT, MasjidSimpan.atur(this).jumat, arah);
        } else if (b == Baris.TAMPIL_KAS || b == Baris.TAMPIL_INFAK) {
            String kunci = b == Baris.TAMPIL_KAS ? "tampil_kas" : "tampil_infak";
            prefs.edit().putBoolean(kunci, !prefs.getBoolean(kunci, false)).apply();
        } else if (b == Baris.GANTI_FOTO) {
            int detik = Baris.langkah(Latar.detik(this), arah, Latar.DETIK_MIN, Latar.DETIK_MAKS);
            prefs.edit().putInt("ganti_foto", detik).apply();
        } else if (b == Baris.SCREENSAVER) {
            diamTertunda = Baris.langkah(menitDiam(), arah, 1, 60);
            // Tombol kiri/kanan sering ditekan beruntun; tulis ke TV setelah berhenti sebentar.
            diamHandler.removeCallbacks(terapkanDiam);
            diamHandler.postDelayed(terapkanDiam, 1500);
            segar();
            return;
        } else if (b == Baris.BERANDA) {
            prefs.edit().putBoolean("beranda", !prefs.getBoolean("beranda", true)).apply();
        } else if (b == Baris.TANDA || b == Baris.UCAPAN) {
            String kunci = b == Baris.TANDA ? "tanda" : "ucapan";
            prefs.edit().putBoolean(kunci, !prefs.getBoolean(kunci, true)).apply();
            segar();
            contoh(b);
            return;
        }
        segar();
    }

    private String menit(int n) {
        return panah(n == 0 ? getString(R.string.padam) : getString(R.string.menit, n));
    }

    private String saklar(String kunci) {
        return panah(getString(Updater.prefs(this).getBoolean(kunci, false) ? R.string.nyala : R.string.padam));
    }

    private void putar(String kunci, int[] batas, int kini, int arah) {
        Updater.prefs(this).edit().putInt(kunci, Baris.langkah(kini, arah, batas[0], batas[1])).apply();
    }

    private void dataHp() {
        if (!Baris.bolehDialog(isFinishing(), isDestroyed())) return;
        String ip = Remote.address();
        new android.app.AlertDialog.Builder(this).setTitle(R.string.baris_data_hp)
                .setMessage(ip == null ? getString(R.string.tanpa_jaringan) : getString(R.string.data_hp_buka,
                        "http://" + ip + ":" + Remote.PORT + "/masjid", Remote.pin(this)))
                .setPositiveButton(R.string.tutup, null).show();
    }

    private void cekPembaruan() {
        if (Pasang.repo(this).isEmpty()) {
            toast(getString(R.string.pembaruan_belum));
            return;
        }
        android.content.Context app = getApplicationContext();
        new Thread(() -> {
            Pembaruan u = Pasang.tarik(app);
            runOnUiThread(() -> {
                segar();
                if (!Pasang.lebihBaru(this, u)) toast(getString(R.string.sudah_terbaru));
                else if (Baris.bolehDialog(isFinishing(), isDestroyed())) {
                    new AlertDialog.Builder(this).setTitle(getString(R.string.versi_ada, u.versiNama))
                            .setPositiveButton(R.string.pasang, (d, i) -> {
                                toast(getString(R.string.mengunduh_apk));
                                new Thread(() -> {
                                    if (!Pasang.pasang(app, u)) runOnUiThread(() -> toast(getString(R.string.pasang_gagal)));
                                }).start();
                            })
                            .setNegativeButton(R.string.tutup, null).show();
                }
            });
        }).start();
    }

    private void tanyaPulihkan() {
        if (!Baris.bolehDialog(isFinishing(), isDestroyed())) return;
        new AlertDialog.Builder(this).setTitle(R.string.baris_pulihkan).setMessage(R.string.pulihkan_tanya)
                // Fokus awal di Tutup agar tidak terpulihkan karena OK ditekan dua kali.
                .setPositiveButton(R.string.pulihkan_tombol, (d, i) -> pulihkan())
                .setNegativeButton(R.string.tutup, null).show()
                .getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus();
    }

    private int diamTertunda = 0;
    private final android.os.Handler diamHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable terapkanDiam = this::terapkanDiamSekarang;

    @Override protected void onPause() {
        super.onPause();
        if (diamTertunda > 0) terapkanDiamSekarang();
    }

    /** Menit sampai screensaver mulai: nilai yang baru diubah, atau yang sedang dipakai TV. */
    private int menitDiam() {
        if (diamTertunda > 0) return diamTertunda;
        return Baris.menitDiam(android.provider.Settings.System.getInt(getContentResolver(),
                android.provider.Settings.System.SCREEN_OFF_TIMEOUT, 300000));
    }

    /** Menulis waktu tunggu ke TV lewat sambungan ADB yang sama dengan pemulihan; nilai awalnya dicatat untuk Pulihkan. */
    private void terapkanDiamSekarang() {
        diamHandler.removeCallbacks(terapkanDiam);
        int menit = diamTertunda;
        if (menit <= 0) return;
        int awal = android.provider.Settings.System.getInt(getContentResolver(),
                android.provider.Settings.System.SCREEN_OFF_TIMEOUT, 300000);
        File berkas = new File(getExternalFilesDir(null), Pulihkan.BERKAS);
        android.content.Context app = getApplicationContext();
        new Thread(() -> {
            int gagal = Remote.jalankan(app, java.util.Collections.singletonList(
                    "settings put system screen_off_timeout " + menit * 60000));
            if (gagal == 0) catatDiamAwal(berkas, awal);
            runOnUiThread(() -> {
                if (diamTertunda == menit) diamTertunda = 0;
                if (!isFinishing() && !isDestroyed()) segar();
                if (gagal != 0) toast(getString(gagal < 0 ? R.string.pulihkan_izin : R.string.diam_gagal));
            });
        }).start();
    }

    private static void catatDiamAwal(File berkas, int awal) {
        try {
            String isi = berkas.exists() ? new String(java.nio.file.Files.readAllBytes(berkas.toPath()),
                    java.nio.charset.StandardCharsets.UTF_8) : "";
            if (isi.contains("atur system screen_off_timeout")) return;
            String tambah = (isi.isEmpty() || isi.endsWith("\n") ? "" : "\n") + "atur system screen_off_timeout " + awal + "\n";
            java.nio.file.Files.write(berkas.toPath(), tambah.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (java.io.IOException ignored) { }
    }

    private void pulihkan() {
        File berkas = new File(getExternalFilesDir(null), Pulihkan.BERKAS);
        List<String> perintah;
        try {
            perintah = Pulihkan.perintah(new String(java.nio.file.Files.readAllBytes(berkas.toPath()),
                    java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.io.IOException e) {
            perintah = java.util.Collections.emptyList();
        }
        if (perintah.isEmpty()) {
            toast(getString(R.string.pulihkan_kosong));
            return;
        }
        toast(getString(R.string.menunggu_izin));
        android.content.Context app = getApplicationContext();
        List<String> semua = perintah;
        new Thread(() -> {
            int gagal = Remote.jalankan(app, semua);
            if (gagal == 0) berkas.delete();
            runOnUiThread(() -> toast(gagal < 0 ? getString(R.string.pulihkan_izin)
                    : gagal == 0 ? getString(R.string.pulihkan_selesai, semua.size())
                    : getString(R.string.pulihkan_gagal, gagal)));
        }).start();
    }

    private void tekan(Baris b) {
        if (b == Baris.LOKASI) pilihWilayah();
        else if (b == Baris.REMOTE) pickRemote();
        else if (b == Baris.MODE) pilihMode();
        else if (b == Baris.DATA_HP) dataHp();
        else if (b == Baris.PEMBARUAN) cekPembaruan();
        else if (b == Baris.PULIHKAN) tanyaPulihkan();
        else if (b == Baris.SAPAAN) tulisSapaan();
        else if (b == Baris.TANDA || b == Baris.UCAPAN) {
            if (bunyi == b) stop();
            else contoh(b);
        }
        else if (salat(b) != null) {
            // OK: dengarkan contoh, tekan lagi untuk berhenti.
            if (bunyi == b) stop();
            else if (!Sounds.OFF.equals(Updater.prefs(this).getString("suara_" + salat(b), ""))) {
                Schedule.Prayer p = salat(b);
                play(Sounds.choose(root, p, Updater.prefs(this).getString("suara_" + p, "")));
                bunyi = b;
            }
        } else ganti(b, 1);
    }

    private boolean serviceOn() {
        String on = android.provider.Settings.Secure.getString(getContentResolver(),
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return on != null && on.contains(getPackageName() + "/");
    }

    // Kembali dari Aksesibilitas: peringatan digambar ulang.
    @Override protected void onRestart() {
        super.onRestart();
        draw();
    }

    private String todayText() {
        SharedPreferences p = Updater.prefs(this);
        String day = hariIniDiKota().toString();
        for (String line : Updater.read(this).split("\n")) {
            String[] f = line.split(",");
            if (f.length >= 6 && f[0].equals(day)) {
                String[] salat = getResources().getStringArray(R.array.salat);
                return getString(R.string.hari_ini, salat[0], f[1], salat[1], f[2], salat[2], f[3], salat[3], f[4], salat[4], f[5],
                        "MD".equals(Hijri.lembaga(p)) ? "KHGT Muhammadiyah" : Negara.saved(p).sumber);
            }
        }
        return getString(Negara.wilayah(p).isEmpty() ? R.string.pilih_lokasi : R.string.jadwal_belum);
    }

    private String[] bulan() {
        return getResources().getStringArray(R.array.bulan_hijriah);
    }

    private interface Fetch { List<Kemenag.Item> run() throws Exception; }

    private void choose(String title, Fetch fetch, java.util.function.Consumer<Kemenag.Item> then) {
        new Thread(() -> {
            try {
                List<Kemenag.Item> items = fetch.run();
                String[] names = new String[items.size()];
                for (int i = 0; i < names.length; i++) names[i] = items.get(i).name;
                runOnUiThread(() -> {
                    if (!Baris.bolehDialog(isFinishing(), isDestroyed())) return;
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
        muatUlang();
    }

    private void pilihWilayah() {
        SharedPreferences prefs = Updater.prefs(this);
        Negara n = Negara.saved(prefs);
        if (n == Negara.ID) pickProvince();
        else if (n == Negara.BN) daftar(getString(R.string.kota), Negara.DISTRIK_BRUNEI, i -> {
            prefs.edit().putString("distrik_bn", Negara.DISTRIK_BRUNEI[i]).commit();
            muatUlang();
        });
        else if (n == Negara.MY) pilihZona();
    }

    // Zona JAKIM: "kode|negeri|wilayah" per baris.
    private void pilihZona() {
        List<String[]> zona = new java.util.ArrayList<>();
        try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(
                getAssets().open("zon_my.txt"), java.nio.charset.StandardCharsets.UTF_8))) {
            for (String s; (s = r.readLine()) != null; ) if (s.split("\\|").length == 3) zona.add(s.split("\\|"));
        } catch (java.io.IOException e) {
            return;
        }
        List<String> negeri = new java.util.ArrayList<>();
        for (String[] z : zona) if (!negeri.contains(z[1])) negeri.add(z[1]);
        daftar(getString(R.string.provinsi), negeri.toArray(new String[0]), i -> {
            List<String[]> di = new java.util.ArrayList<>();
            for (String[] z : zona) if (z[1].equals(negeri.get(i))) di.add(z);
            String[] nama = new String[di.size()];
            for (int k = 0; k < nama.length; k++) nama[k] = di.get(k)[0] + "  " + di.get(k)[2];
            daftar(getString(R.string.kota), nama, k -> {
                Updater.prefs(this).edit().putString("zona_my", di.get(k)[0]).putString("negeri_my", di.get(k)[1]).commit();
                muatUlang();
            });
        });
    }

    private void daftar(String judul, String[] isi, java.util.function.IntConsumer pilih) {
        if (!Baris.bolehDialog(isFinishing(), isDestroyed())) return;
        new AlertDialog.Builder(this).setTitle(judul).setItems(isi, (d, i) -> pilih.accept(i)).show();
    }

    // Wilayah berganti: jadwal lama dibuang lalu diunduh yang baru.
    private void muatUlang() {
        Updater.file(this).delete();
        unduhUlang();
    }

    private void unduhUlang() {
        segar();
        if (Negara.wilayah(Updater.prefs(this)).isEmpty()) return;
        toast(getString(R.string.mengunduh));
        new Thread(() -> {
            boolean ok = Updater.update(getApplicationContext());
            runOnUiThread(() -> {
                segar();
                toast(getString(ok ? R.string.tersimpan : R.string.gagal_unduh));
            });
        }).start();
    }

    private void toast(String text) {
        android.widget.Toast.makeText(this, text, android.widget.Toast.LENGTH_LONG).show();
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
                    // Digambar ulang: peringatan layanan bergantung pada remote.
                    fokus = Baris.REMOTE;
                    draw();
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

    /** Contoh bel, atau bel dan ucapan imsak lalu berbuka, sesuai setelan. */
    private void contoh(Baris b) {
        stop();
        // Bel dimatikan: tidak ada yang perlu diputar.
        if (b == Baris.TANDA && !Updater.prefs(this).getBoolean("tanda", true)) return;
        restoreVolume = Volume.apply(this, Volume.saved(this));
        if (b == Baris.TANDA) suara.bel(this);
        else suara.tanda(this, "imsak", () -> suara.tanda(this, "berbuka", () -> { }));
        bunyi = b;
    }

    private void tulisSapaan() {
        if (!Baris.bolehDialog(isFinishing(), isDestroyed())) return;
        android.widget.EditText isian = new android.widget.EditText(this);
        isian.setSingleLine(true);
        isian.setFilters(new android.text.InputFilter[] { new android.text.InputFilter.LengthFilter(48) });
        isian.setText(Updater.prefs(this).getString("sapaan", ""));
        isian.setHint(R.string.sapaan_petunjuk);
        // Tombol Selesai/OK di keyboard menyimpan dan menutup keyboard, jadi tombol Simpan tidak perlu dikejar.
        isian.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        Runnable simpan = () -> {
            Updater.prefs(this).edit().putString("sapaan", isian.getText().toString().trim()).apply();
            segar();
        };
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.baris_sapaan).setView(isian)
                .setPositiveButton(R.string.simpan_sapaan, (d, i) -> simpan.run())
                .setNegativeButton(R.string.tutup, null).create();
        isian.setOnEditorActionListener((v, aksi, kejadian) -> {
            boolean enter = kejadian != null && kejadian.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && kejadian.getAction() == KeyEvent.ACTION_DOWN;
            if (aksi != android.view.inputmethod.EditorInfo.IME_ACTION_DONE && !enter) return false;
            simpan.run();
            dialog.dismiss();
            return true;
        });
        // Jendela dialog menyusut di atas keyboard supaya tombolnya tetap terlihat; keyboard ditutup bersama dialog.
        dialog.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        dialog.setOnDismissListener(d -> {
            android.view.inputmethod.InputMethodManager im = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (im != null) im.hideSoftInputFromWindow(isian.getWindowToken(), 0);
        });
        dialog.show();
        isian.requestFocus();
    }

    private void stop() {
        suara.stop();
        if (preview != null) preview.release();
        preview = null;
        bunyi = null;
        if (restoreVolume != null) restoreVolume.run();
        restoreVolume = null;
    }

    @Override protected void onStop() {
        stop();
        super.onStop();
    }
}
