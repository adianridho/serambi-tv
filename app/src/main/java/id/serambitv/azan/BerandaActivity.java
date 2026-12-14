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

/** Beranda mode Umum dan Muslim: jam, tanggal, latar, dan lima ubin aplikasi. */
public class BerandaActivity extends Activity {
    private static final int EMAS = Color.rgb(218, 180, 106);
    private static final int KUNING = Color.rgb(242, 180, 87);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Context2 gaya;
    private ImageView latar;
    private Slide slide;
    private TextView sapa, jam, tanggal, hijriah, ramadan, kredit;
    private Context teks;
    private boolean muslim;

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
        page.setClipChildren(false);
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
        baris.addView(hari, new LinearLayout.LayoutParams(0, -2, 1));
        baris.addView(tombol(R.string.tombol_input, v -> masukan()));
        baris.addView(tombol(R.string.tombol_wifi, v -> buka(new Intent(Settings.ACTION_WIFI_SETTINGS))));
        baris.addView(tombol(R.string.tombol_setelan, v -> buka(new Intent(this, MainActivity.class))));
        page.addView(baris);

        page.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout ubin = new LinearLayout(this);
        ubin.setGravity(Gravity.BOTTOM);
        ubin.setClipChildren(false);
        String[] nama = teks.getResources().getStringArray(R.array.kategori);
        for (Kategori k : Kategori.values()) {
            TextView t = tulisan(20, gaya.teks);
            t.setText(nama[k.ordinal()]);
            t.setGravity(Gravity.CENTER);
            t.setFocusable(true);
            t.setClickable(true);
            sorot(t, false);
            t.setOnFocusChangeListener((v, ada) -> sorot(t, ada));
            t.setOnClickListener(v -> pilih(k, nama[k.ordinal()]));
            // Muslim: lengkung serambi; Umum: kartu di bawah garis.
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(muslim ? 180 : 96), 1);
            lp.setMargins(dp(8), 0, dp(8), 0);
            ubin.addView(t, lp);
            if (k == Kategori.VIDEO) t.requestFocus();
        }
        page.addView(ubin);
        View garis = new View(this);
        garis.setBackgroundColor(gaya.garis);
        LinearLayout.LayoutParams lg = new LinearLayout.LayoutParams(-1, dp(3));
        lg.setMargins(0, muslim ? 0 : dp(16), 0, 0);
        page.addView(garis, lg);
        kredit = tulisan(11, gaya.redup);
        kredit.setGravity(Gravity.END);
        kredit.setPadding(0, dp(8), 0, 0);
        page.addView(kredit, new LinearLayout.LayoutParams(-1, -2));

        setContentView(root);
        ubin.getChildAt(0).requestFocus();
        slide = new Slide(this);
        segar();
    }

    private void segar() {
        LocalDateTime now = LocalDateTime.now(muslim
                ? Kemenag.zone(Updater.prefs(this).getString("prov", "")) : java.time.ZoneId.systemDefault());
        jam.setText(now.format(DateTimeFormatter.ofPattern("HH:mm")));
        sapa.setText(muslim ? "Assalamualaikum" : teks.getResources().getStringArray(R.array.sapaan)[Kategori.waktu(now.getHour())]);
        tanggal.setText(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Bahasa.locale(this))));
        hijriah.setVisibility(muslim ? View.VISIBLE : View.GONE);
        int sisa = muslim ? Hijri.hariKeRamadan(now.toLocalDate(), Hijri.saved(this)) : -1;
        ramadan.setVisibility(sisa > 0 ? View.VISIBLE : View.GONE);
        if (muslim) hijriah.setText(Hijri.label(now.toLocalDate(), Hijri.saved(this),
                teks.getResources().getStringArray(R.array.bulan_hijriah)));
        if (sisa > 0) ramadan.setText(teks.getResources().getQuantityString(R.plurals.ramadan_lagi, sisa, sisa));
        slide.tampil(latar, kredit);
    }

    private void pilih(Kategori k, String judul) {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> semua = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0);
        List<String> paket = new ArrayList<>(), nama = new ArrayList<>();
        for (ResolveInfo r : semua) {
            String p = r.activityInfo.packageName;
            if (p.equals(getPackageName()) || !k.memuat(p) || paket.contains(p)) continue;
            paket.add(p);
            nama.add(r.loadLabel(pm).toString());
        }
        if (paket.isEmpty()) {
            android.widget.Toast.makeText(this, teks.getString(R.string.belum_ada_aplikasi), android.widget.Toast.LENGTH_LONG).show();
        } else if (paket.size() == 1) {
            buka(pm.getLeanbackLaunchIntentForPackage(paket.get(0)));
        } else {
            new AlertDialog.Builder(this).setTitle(judul)
                    .setItems(nama.toArray(new String[0]), (d, i) -> buka(pm.getLeanbackLaunchIntentForPackage(paket.get(i))))
                    .show();
        }
    }

    // Daftar sumber (HDMI, siaran) milik sistem TV.
    private void masukan() {
        buka(new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUri(0).buildUpon().path("passthrough").build()),
                new Intent("android.settings.TV_INPUT_SETTINGS"), new Intent(Settings.ACTION_SETTINGS));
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

    private void sorot(TextView t, boolean ada) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(ada ? gaya.teks : gaya.ubin);
        if (muslim) {
            float a = dp(90);
            g.setCornerRadii(new float[] { a, a, a, a, 0, 0, 0, 0 });
            g.setStroke(dp(2), EMAS);
        } else g.setCornerRadius(dp(10));
        t.setBackground(g);
        t.setTextColor(ada ? gaya.dasar : gaya.teks);
        t.setTranslationY(ada && muslim ? -dp(14) : 0);
    }

    private GradientDrawable bulat(int isi, int garis, int sudut) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(isi);
        g.setStroke(dp(1), garis);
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
