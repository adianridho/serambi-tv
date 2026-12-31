package id.serambitv.azan;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.tv.TvContract;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Beranda mode Umum dan Muslim: jam, tanggal, latar, dan deretan logo aplikasi. */
public class BerandaActivity extends Activity {
    private static final int EMAS = Color.rgb(218, 180, 106);
    private static final int KUNING = Color.rgb(242, 180, 87);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Context2 gaya;
    private ImageView latar;
    private Slide slide;
    private TextView sapa, jam, tanggal, hijriah, menuju, ramadan, kredit;
    private final TextView[] waktu = new TextView[5];
    private LinearLayout barisSalat;
    private TextView ajakan;
    private long jadwalPada = -1;
    private Context teks;
    private boolean muslim;
    private GarisLangit garis;
    private Schedule jadwal;
    private String fokusPaket = "";
    private android.widget.PopupWindow terbuka;

    private static final class Context2 {
        int dasar, ubin, teks, redup, garis;
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            segar();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onResume() {
        super.onResume();
        if (Mode.saved(this) == Mode.MASJID) {
            startActivity(new Intent(this, MasjidActivity.class));
            return;
        }
        // Digambar ulang tiap kembali: mode, bahasa, atau latar bisa saja berubah.
        gambar();
        handler.post(tick);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(tick);
        // Tanpa ini popup tertinggal di layar saat tombol Home ditekan.
        if (terbuka != null) terbuka.dismiss();
        super.onPause();
    }

    // Di beranda, Back tidak keluar ke mana-mana.
    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() { }

    private void gambar() {
        teks = Bahasa.wrap(this);
        Mode mode = Mode.saved(this);
        muslim = mode != null && mode.azan();
        gaya = new Context2();
        gaya.dasar = muslim ? Color.rgb(15, 42, 34) : Color.rgb(16, 23, 34);
        gaya.ubin = muslim ? Color.rgb(23, 59, 48) : Color.rgb(29, 39, 54);
        gaya.teks = muslim ? Color.rgb(246, 241, 228) : Color.rgb(244, 246, 248);
        gaya.redup = muslim ? Color.rgb(197, 211, 201) : Color.rgb(183, 192, 204);
        gaya.garis = muslim ? EMAS : KUNING;

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(gaya.dasar);
        latar = new ImageView(this);
        latar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(latar, new FrameLayout.LayoutParams(-1, -1));
        View teduh = new View(this);
        teduh.setBackgroundColor(muslim ? Color.argb(204, 8, 30, 23) : Color.argb(173, 16, 23, 34));
        root.addView(teduh, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(48), dp(32), dp(48), dp(20));
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout atas = new LinearLayout(this);
        atas.setGravity(Gravity.CENTER_VERTICAL);
        sapa = tulisan(18, muslim ? EMAS : gaya.redup);
        atas.addView(sapa, new LinearLayout.LayoutParams(0, -2, 1));
        ramadan = tulisan(16, Color.rgb(16, 42, 34));
        ramadan.setPadding(dp(16), dp(6), dp(16), dp(6));
        ramadan.setBackground(bulat(EMAS, EMAS, 24));
        atas.addView(ramadan);
        page.addView(atas);

        LinearLayout baris = new LinearLayout(this);
        baris.setGravity(Gravity.CENTER_VERTICAL);
        jam = tulisan(100, gaya.teks);
        jam.setIncludeFontPadding(false);
        jam.setFontVariationSettings("'wght' 300");
        baris.addView(jam);
        LinearLayout hari = new LinearLayout(this);
        hari.setOrientation(LinearLayout.VERTICAL);
        hari.setPadding(dp(24), 0, 0, 0);
        tanggal = tulisan(24, gaya.teks);
        hijriah = tulisan(24, EMAS);
        hari.addView(tanggal);
        hari.addView(hijriah);
        menuju = tulisan(22, gaya.teks);
        menuju.setFontFeatureSettings("tnum");
        menuju.setVisibility(View.GONE);
        hari.addView(menuju);
        baris.addView(hari, new LinearLayout.LayoutParams(0, -2, 1));
        baris.addView(tombol(R.string.tombol_input, this::masukan));
        baris.addView(tombol(R.string.tombol_wifi, this::jaringan));
        baris.addView(tombol(R.string.tombol_setelan, v -> buka(new Intent(Settings.ACTION_SETTINGS))));
        page.addView(baris);

        page.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1));
        if (muslim) page.addView(salat(), new LinearLayout.LayoutParams(-1, -2));
        page.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1));
        TextView nama = tulisan(30, gaya.teks);
        nama.setPadding(dp(8), 0, 0, dp(4));
        nama.setSingleLine(true);
        page.addView(nama);
        View pertama = deretan(page, nama);
        garis = new GarisLangit(this);
        jadwal = null;
        jadwalPada = -1;
        LinearLayout.LayoutParams lg = new LinearLayout.LayoutParams(-1, dp(24));
        lg.setMargins(0, dp(2), 0, 0);
        page.addView(garis, lg);
        kredit = tulisan(11, gaya.redup);
        kredit.setGravity(Gravity.END);
        kredit.setPadding(0, dp(8), 0, 0);
        page.addView(kredit, new LinearLayout.LayoutParams(-1, -2));

        setContentView(root);
        slide = new Slide(this);
        segar();
        // Kota belum dipilih: ajakannya disorot dulu, karena tanpa kota azan tidak berbunyi.
        View awal = muslim && tanpaKota() ? ajakan : pertama;
        if (awal == null) return;
        awal.requestFocus();
        // Diminta lagi setelah tersusun: fokus bawaan bisa merebut ke tombol pertama.
        awal.post(awal::requestFocus);
    }

    private boolean tanpaKota() {
        return Negara.wilayah(Updater.prefs(this)).isEmpty();
    }

    /** Lima waktu salat hari ini; diganti ajakan bila kota belum dipilih atau jadwalnya belum terunduh. */
    private View salat() {
        FrameLayout wadah = new FrameLayout(this);
        barisSalat = new LinearLayout(this);
        for (int i = 0; i < 5; i++) {
            waktu[i] = tulisan(20, gaya.teks);
            waktu[i].setGravity(Gravity.CENTER);
            waktu[i].setSingleLine(true);
            waktu[i].setPadding(dp(4), dp(9), dp(4), dp(9));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            lp.setMargins(i == 0 ? 0 : dp(5), 0, i == 4 ? 0 : dp(5), 0);
            barisSalat.addView(waktu[i], lp);
        }
        wadah.addView(barisSalat, new FrameLayout.LayoutParams(-1, -2));
        ajakan = tombol(R.string.pilih_lokasi, v -> buka(new Intent(this, MainActivity.class).putExtra("kota", tanpaKota())));
        ajakan.setTextSize(20);
        wadah.addView(ajakan, new FrameLayout.LayoutParams(-2, -2));
        return wadah;
    }

    private void segarSalat(LocalDateTime now) {
        // Jadwal dibaca ulang hanya bila berkasnya berubah.
        long pada = Updater.file(this).lastModified();
        if (jadwal == null || pada != jadwalPada) {
            jadwalPada = pada;
            jadwal = Schedule.parse(Updater.read(this));
        }
        java.time.LocalTime[] hariIni = jadwal.times(now.toLocalDate());
        boolean ada = hariIni != null && !tanpaKota();
        barisSalat.setVisibility(ada ? View.VISIBLE : View.GONE);
        ajakan.setVisibility(ada ? View.GONE : View.VISIBLE);
        String hitung = ada ? JadwalDream.menuju(this, teks, jadwal, now) : "";
        menuju.setText(hitung);
        menuju.setVisibility(hitung.isEmpty() ? View.GONE : View.VISIBLE);
        if (!ada) {
            ajakan.setText(teks.getString(tanpaKota() ? R.string.pilih_lokasi : R.string.jadwal_belum));
            return;
        }
        String[] nama = teks.getResources().getStringArray(R.array.salat);
        Schedule.Next n = jadwal.next(now);
        for (int i = 0; i < 5; i++) {
            boolean sorot = n != null && n.prayer.ordinal() == i;
            // Lewat Isya, yang disorot adalah Subuh besok beserta jamnya.
            waktu[i].setText(nama[i] + "  " + (sorot ? n.at.toLocalTime() : hariIni[i]));
            waktu[i].setTextColor(sorot ? gaya.dasar : gaya.teks);
            waktu[i].setBackground(sorot ? bulat(EMAS, EMAS, 14) : bulat(Color.argb(210, 23, 59, 48), Color.TRANSPARENT, 14, 0));
        }
    }

    private void segar() {
        LocalDateTime now = LocalDateTime.now(muslim
                ? Negara.zona(this) : java.time.ZoneId.systemDefault());
        jam.setText(now.format(DateTimeFormatter.ofPattern("HH:mm")));
        sapa.setText(Dok.sapaan(Updater.prefs(this).getString("sapaan", ""),
                muslim ? "Assalamualaikum" : teks.getResources().getStringArray(R.array.sapaan)[Dok.waktu(now.getHour())]));
        tanggal.setText(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Bahasa.locale(this))));
        hijriah.setVisibility(muslim ? View.VISIBLE : View.GONE);
        int sisa = muslim ? Hijri.hariKeRamadan(now.toLocalDate(), Hijri.saved(this)) : -1;
        ramadan.setVisibility(sisa > 0 ? View.VISIBLE : View.GONE);
        if (muslim) hijriah.setText(Hijri.label(now.toLocalDate(), Hijri.saved(this),
                teks.getResources().getStringArray(R.array.bulan_hijriah)));
        if (sisa > 0) ramadan.setText(teks.getResources().getQuantityString(R.plurals.ramadan_lagi, sisa, sisa));
        // Muslim memakai terbit dan Maghrib dari jadwal resmi; selain itu jam 6 pagi dan 6 sore.
        java.time.LocalTime terbit = java.time.LocalTime.of(6, 0), tenggelam = java.time.LocalTime.of(18, 0);
        if (muslim) segarSalat(now);
        if (jadwal != null) {
            java.time.LocalTime[] salat = jadwal.times(now.toLocalDate()), lain = jadwal.extras(now.toLocalDate());
            if (salat != null) tenggelam = salat[Schedule.Prayer.MAGHRIB.ordinal()];
            if (lain != null) terbit = lain[1];
        }
        garis.atur(WaktuLangit.siang(now.toLocalTime(), terbit, tenggelam),
                WaktuLangit.posisi(now.toLocalTime(), terbit, tenggelam), gaya.garis);
        slide.tampil(latar, kredit);
    }

    /**
     * Semua aplikasi TV sebagai banner berlogo, lima per baris; baris berikutnya terlihat sebagian.
     * Mengembalikan kartu yang perlu difokus.
     */
    private View deretan(LinearLayout page, TextView nama) {
        PackageManager pm = getPackageManager();
        java.util.Map<String, ResolveInfo> info = new java.util.HashMap<>();
        List<String[]> daftar = new ArrayList<>();
        for (ResolveInfo r : pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0)) {
            String p = r.activityInfo.packageName;
            info.put(p, r);
            daftar.add(new String[] { p, r.loadLabel(pm).toString() });
        }
        if (daftar.isEmpty()) nama.setText(teks.getString(R.string.belum_ada_aplikasi));

        LinearLayout semua = new LinearLayout(this);
        semua.setOrientation(LinearLayout.VERTICAL);
        semua.setClipChildren(false);
        semua.setPadding(0, dp(8), 0, dp(8));
        LinearLayout baris = null;
        View pertama = null, terpilih = null;
        List<String> urutan = Dok.urut(daftar);
        for (int i = 0; i < urutan.size(); i++) {
            if (i % 5 == 0) {
                baris = new LinearLayout(this);
                baris.setClipChildren(false);
                semua.addView(baris, new LinearLayout.LayoutParams(-1, -2));
            }
            String p = urutan.get(i);
            ResolveInfo r = info.get(p);
            String judul = r.loadLabel(pm).toString();
            View kartu = kartu(pm, r, judul);
            kartu.setOnFocusChangeListener((v, ada) -> {
                v.setScaleX(ada ? 1.1f : 1f);
                v.setScaleY(ada ? 1.1f : 1f);
                v.setForeground(ada ? bulat(Color.TRANSPARENT, muslim ? EMAS : Color.WHITE, 12, 3) : null);
                if (ada) {
                    fokusPaket = p;
                    nama.setText(judul);
                }
            });
            kartu.setOnClickListener(v -> buka(pm.getLeanbackLaunchIntentForPackage(p)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(152), dp(86));
            lp.setMargins(dp(9), dp(8), dp(9), dp(8));
            baris.addView(kartu, lp);
            if (pertama == null) pertama = kartu;
            if (p.equals(fokusPaket)) terpilih = kartu;
        }
        android.widget.ScrollView gulir = new android.widget.ScrollView(this);
        gulir.setVerticalScrollBarEnabled(false);
        gulir.addView(semua);
        page.addView(gulir, new LinearLayout.LayoutParams(-1, dp(156)));
        return terpilih != null ? terpilih : pertama;
    }

    /** Banner milik aplikasi itu sendiri; bila tidak punya, ikon dan namanya. */
    private View kartu(PackageManager pm, ResolveInfo r, String judul) {
        android.graphics.drawable.Drawable banner = r.activityInfo.loadBanner(pm);
        if (banner == null) banner = r.activityInfo.applicationInfo.loadBanner(pm);
        FrameLayout k = new FrameLayout(this);
        k.setBackground(bulat(gaya.ubin, Color.TRANSPARENT, 12, 0));
        k.setClipToOutline(true);
        k.setFocusable(true);
        k.setClickable(true);
        k.setDefaultFocusHighlightEnabled(false);
        k.setContentDescription(judul);
        if (banner != null) {
            ImageView g = new ImageView(this);
            g.setScaleType(ImageView.ScaleType.CENTER_CROP);
            g.setImageDrawable(banner);
            k.addView(g, new FrameLayout.LayoutParams(-1, -1));
        } else {
            LinearLayout isi = new LinearLayout(this);
            isi.setGravity(Gravity.CENTER);
            isi.setPadding(dp(8), 0, dp(8), 0);
            ImageView g = new ImageView(this);
            g.setImageDrawable(r.loadIcon(pm));
            isi.addView(g, new LinearLayout.LayoutParams(dp(40), dp(40)));
            TextView t = tulisan(14, gaya.teks);
            t.setText(judul);
            t.setMaxLines(2);
            t.setPadding(dp(8), 0, 0, 0);
            isi.addView(t, new LinearLayout.LayoutParams(-2, -2));
            k.addView(isi, new FrameLayout.LayoutParams(-1, -1));
        }
        return k;
    }

    // Sumber gambar TV (HDMI, AV, siaran) sebagai popup di bawah tombolnya.
    private void masukan(View di) {
        List<String> nama = new ArrayList<>();
        List<Runnable> aksi = new ArrayList<>();
        android.media.tv.TvInputManager tim = (android.media.tv.TvInputManager) getSystemService(TV_INPUT_SERVICE);
        if (tim != null) {
            List<android.media.tv.TvInputInfo> sumber = new ArrayList<>(tim.getTvInputList());
            sumber.removeIf(x -> !x.isPassthroughInput() || x.isHidden(this));
            sumber.sort((x, y) -> String.valueOf(x.loadLabel(this)).compareToIgnoreCase(String.valueOf(y.loadLabel(this))));
            for (android.media.tv.TvInputInfo x : sumber) {
                nama.add(String.valueOf(x.loadLabel(this)));
                aksi.add(() -> buka(new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(x.getId()))));
            }
        }
        Intent siaran = getPackageManager().getLeanbackLaunchIntentForPackage("com.mitv.livetv");
        if (siaran != null) {
            nama.add(teks.getString(R.string.siaran_tv));
            aksi.add(() -> buka(siaran));
        }
        // TV yang tidak melaporkan sumbernya: pakai pengaturan milik TV.
        if (nama.isEmpty()) {
            buka(new Intent("android.settings.TV_INPUT_SETTINGS"), new Intent(Settings.ACTION_SETTINGS));
            return;
        }
        popup(di, null, nama, aksi);
    }

    // Status jaringan; menyambungkan Wi-Fi hanya bisa lewat layar milik TV.
    private void jaringan(View di) {
        android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
        android.net.NetworkCapabilities c = cm.getNetworkCapabilities(cm.getActiveNetwork());
        String status = teks.getString(c == null ? R.string.jaringan_putus
                : c.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) ? R.string.jaringan_kabel
                : R.string.jaringan_wifi);
        if (c != null) status += "\nIP " + Remote.address();
        popup(di, status, java.util.Collections.singletonList(teks.getString(R.string.pilih_jaringan)),
                java.util.Collections.singletonList(() -> buka(new Intent(Settings.ACTION_WIFI_SETTINGS))));
    }

    private void popup(View di, String judul, List<String> nama, List<Runnable> aksi) {
        LinearLayout isi = new LinearLayout(this);
        isi.setOrientation(LinearLayout.VERTICAL);
        isi.setPadding(dp(8), dp(8), dp(8), dp(8));
        isi.setBackground(bulat(gaya.dasar, gaya.garis, 14));
        android.widget.PopupWindow p = new android.widget.PopupWindow(isi, dp(220), -2, true);
        if (judul != null) {
            TextView t = tulisan(14, gaya.redup);
            t.setText(judul);
            t.setPadding(dp(14), dp(6), dp(14), dp(10));
            isi.addView(t);
        }
        for (int i = 0; i < nama.size(); i++) {
            Runnable jalankan = aksi.get(i);
            TextView t = tulisan(17, gaya.teks);
            t.setText(nama.get(i));
            t.setFocusable(true);
            t.setClickable(true);
            t.setPadding(dp(14), dp(10), dp(14), dp(10));
            t.setOnFocusChangeListener((v, ada) -> {
                v.setBackground(ada ? bulat(gaya.teks, gaya.teks, 10) : null);
                t.setTextColor(ada ? gaya.dasar : gaya.teks);
            });
            t.setOnClickListener(v -> {
                p.dismiss();
                jalankan.run();
            });
            isi.addView(t, new LinearLayout.LayoutParams(-1, -2));
        }
        terbuka = p;
        p.setElevation(dp(12));
        p.showAsDropDown(di, di.getWidth() - dp(220), dp(8));
    }

    /** Buka yang pertama bisa dibuka. */
    private void buka(Intent... pilihan) {
        for (Intent i : pilihan) {
            if (i == null) continue;
            try {
                startActivity(i);
                return;
            } catch (android.content.ActivityNotFoundException | SecurityException ignored) {
                // coba yang berikutnya
            }
        }
        android.widget.Toast.makeText(this, teks.getString(R.string.belum_ada_aplikasi), android.widget.Toast.LENGTH_LONG).show();
    }

    private TextView tombol(int isi, View.OnClickListener klik) {
        TextView t = tulisan(15, gaya.teks);
        t.setText(teks.getString(isi));
        t.setFocusable(true);
        t.setClickable(true);
        t.setPadding(dp(16), dp(8), dp(16), dp(8));
        t.setBackground(bulat(Color.TRANSPARENT, gaya.redup, 24));
        t.setOnFocusChangeListener((v, ada) -> {
            t.setBackground(bulat(ada ? gaya.garis : Color.TRANSPARENT, ada ? gaya.garis : gaya.redup, 24));
            t.setTextColor(ada ? gaya.dasar : gaya.teks);
        });
        t.setOnClickListener(klik);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(dp(8), 0, 0, 0);
        t.setLayoutParams(lp);
        return t;
    }

    private GradientDrawable bulat(int isi, int garis, int sudut) {
        return bulat(isi, garis, sudut, 1);
    }

    private GradientDrawable bulat(int isi, int garis, int sudut, int tebal) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(isi);
        g.setStroke(dp(tebal), garis);
        g.setCornerRadius(dp(sudut));
        return g;
    }

    private TextView tulisan(int ukuran, int warna) {
        TextView t = new TextView(this);
        Typeface font = getResources().getFont(R.font.outfit);
        t.setTypeface(font);
        // Outfit adalah font variabel; bawaannya terlalu tipis untuk dibaca dari jauh.
        t.setFontVariationSettings("'wght' 500");
        t.setDefaultFocusHighlightEnabled(false); // sorotan digambar sendiri
        t.setTextSize(ukuran);
        t.setTextColor(warna);
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
