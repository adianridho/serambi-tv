package id.serambitv.azan;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Pilih mode TV. Memilih hanya menulis kunci "mode"; kota dan suara azan tidak disentuh. */
public class PilihModeActivity extends Activity {
    private static final int LATAR = Color.rgb(12, 24, 20);
    private static final int ISI = Color.rgb(20, 42, 34);
    private static final int EMAS = Color.rgb(218, 180, 106);
    private static final int TEKS = Color.rgb(246, 241, 228);

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Bahasa.wrap(base));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        page.setBackgroundColor(LATAR);
        page.addView(teks(getString(R.string.pilih_judul), 30, TEKS));
        TextView petunjuk = teks(getString(R.string.pilih_petunjuk), 14, Color.LTGRAY);
        petunjuk.setPadding(0, dp(4), 0, dp(20));
        page.addView(petunjuk);
        LinearLayout deret = new LinearLayout(this);
        deret.setGravity(Gravity.CENTER);
        // Kartu yang disorot membesar, jadi beri ruang agar bingkainya tidak terpotong.
        deret.setPadding(dp(16), dp(16), dp(16), dp(16));
        deret.setClipChildren(false);
        deret.setClipToPadding(false);
        page.setClipChildren(false);
        Mode kini = Mode.saved(this);
        View fokus = null;
        for (Mode m : Mode.ditawarkan()) {
            View k = kartu(m, m == kini);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(250), -1);
            lp.setMargins(dp(10), 0, dp(10), 0);
            deret.addView(k, lp);
            if (fokus == null || m == kini) fokus = k;
        }
        page.addView(deret, new LinearLayout.LayoutParams(-2, -2));
        setContentView(page);
        // Setelah tersusun: permintaan fokus di onCreate bisa kalah oleh fokus bawaan ke kartu pertama.
        fokus.post(fokus::requestFocus);
    }

    private View kartu(Mode m, boolean dipakai) {
        boolean umum = m == Mode.UMUM, masjid = m == Mode.MASJID;
        LinearLayout k = new LinearLayout(this);
        k.setOrientation(LinearLayout.VERTICAL);
        k.setGravity(Gravity.CENTER_HORIZONTAL);
        k.setPadding(dp(14), dp(14), dp(14), dp(14));
        k.setFocusable(true);
        k.setDefaultFocusHighlightEnabled(false);
        k.setClickable(true);
        k.addView(teks("10:35", 30, TEKS));
        // Gambaran kecil: Muslim dengan lima waktu salat, Umum hanya pemandangan.
        LinearLayout gambar = new LinearLayout(this);
        gambar.setGravity(Gravity.CENTER);
        if (umum) {
            gambar.addView(kotak(Color.rgb(61, 112, 101)), new LinearLayout.LayoutParams(dp(150), dp(14)));
        } else {
            for (int i = 0; i < 5; i++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(22), dp(28));
                lp.setMargins(dp(3), 0, dp(3), 0);
                gambar.addView(kotak(i == 1 ? EMAS : Color.rgb(31, 74, 59)), lp);
            }
        }
        k.addView(gambar, new LinearLayout.LayoutParams(-1, dp(40)));
        TextView nama = teks(getString(umum ? R.string.mode_umum : masjid ? R.string.mode_masjid : R.string.mode_muslim), 22, TEKS);
        nama.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        nama.setPadding(0, dp(12), 0, dp(8));
        k.addView(nama);
        for (String baris : getResources().getStringArray(umum ? R.array.kartu_umum : masjid ? R.array.kartu_masjid : R.array.kartu_muslim)) {
            TextView t = teks(baris, 13, Color.LTGRAY);
            t.setPadding(0, dp(3), 0, 0);
            k.addView(t);
        }
        if (dipakai) {
            TextView tanda = teks(getString(R.string.dipakai), 12, LATAR);
            tanda.setPadding(dp(14), dp(3), dp(14), dp(3));
            GradientDrawable g = new GradientDrawable();
            g.setColor(EMAS);
            g.setCornerRadius(dp(12));
            tanda.setBackground(g);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.topMargin = dp(10);
            k.addView(tanda, lp);
        }
        sorot(k, false);
        k.setOnFocusChangeListener((v, ada) -> sorot(k, ada));
        k.setOnClickListener(v -> {
            Updater.prefs(this).edit().putString("mode", m.name()).commit();
            finish();
            if (m == Mode.MASJID) startActivity(new android.content.Intent(this, MasjidActivity.class));
        });
        return k;
    }

    private void sorot(View v, boolean ada) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(ISI);
        g.setCornerRadius(dp(16));
        g.setStroke(dp(ada ? 4 : 1), ada ? EMAS : Color.rgb(70, 96, 86));
        v.setBackground(g);
        v.setScaleX(ada ? 1.05f : 1f);
        v.setScaleY(ada ? 1.05f : 1f);
    }

    private View kotak(int warna) {
        View v = new View(this);
        v.setBackgroundColor(warna);
        return v;
    }

    private TextView teks(String isi, int size, int color) {
        TextView t = new TextView(this);
        t.setText(isi);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
