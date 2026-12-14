package id.serambitv.azan;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Layar TV masjid. Digambar pada kanvas 1280x720 seperti rancangannya, lalu diskalakan ke layar. */
public class MasjidActivity extends Activity {
    private static final int HIJAU = Color.rgb(15, 42, 34);
    private static final int ISI = Color.argb(235, 23, 59, 48);
    private static final int EMAS = Color.rgb(217, 180, 106);
    private static final int TEKS = Color.rgb(246, 241, 228);
    private static final String[] ARAB = { "الفجر", "الظهر", "العصر", "المغرب", "العشاء" };

    /** Terlihat di layar; pengingat kecil tidak perlu selama ini. */
    static boolean tampak;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout panggung;
    private float k;
    private Context teks;
    private MasjidData data;
    private Schedule jadwal;
    private Slide slide;
    private ImageView latar;
    private String kunci = "";
    private long dibaca = -1;
    // Teks yang berubah tiap detik.
    private TextView jam, hitung, pil;
    private View isian;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            segar();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        k = getResources().getDisplayMetrics().widthPixels / 1280f;
    }

    @Override protected void onResume() {
        super.onResume();
        if (Mode.saved(this) != Mode.MASJID) {
            finish();
            return;
        }
        tampak = true;
        // Layar penuh: bilah sistem tidak boleh menutupi teks berjalan.
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        teks = Bahasa.wrap(this);
        kunci = "";
        dibaca = -1;
        handler.post(tick);
    }

    @Override protected void onPause() {
        tampak = false;
        handler.removeCallbacks(tick);
        super.onPause();
    }

    // Layar masjid adalah beranda; Back tidak keluar.
    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() { }

    @Override public boolean onKeyUp(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_MENU) {
            startActivity(new Intent(this, MainActivity.class));
            return true;
        }
        return super.onKeyUp(code, e);
    }

    private void segar() {
        // Data dari HP atau jadwal baru dibaca ulang hanya bila berkasnya berubah.
        long ubah = MasjidSimpan.berkas(this).lastModified() * 31 + MasjidSimpan.qris(this).lastModified() * 7
                + Updater.file(this).lastModified();
        if (ubah != dibaca) {
            dibaca = ubah;
            data = MasjidSimpan.baca(this);
            jadwal = Schedule.parse(Updater.read(this));
            kunci = "";
        }
        LocalDateTime now = LocalDateTime.now(Kemenag.zone(Updater.prefs(this).getString("prov", "")));
        MasjidJadwal.Keadaan s = MasjidJadwal.keadaan(jadwal, now, MasjidSimpan.atur(this));
        int layar = 0;
        if (s.fase == MasjidJadwal.Fase.BIASA) {
            boolean kas = Updater.prefs(this).getBoolean("tampil_kas", false);
            boolean infak = Updater.prefs(this).getBoolean("tampil_infak", false);
            layar = MasjidJadwal.layar(System.currentTimeMillis() / 1000, kas, infak);
        }
        // Digambar ulang saat layar berganti; di antaranya cukup angka yang diperbarui.
        String baru = s.fase + "/" + s.salat + "/" + layar + "/" + now.toLocalDate();
        if (!baru.equals(kunci)) {
            kunci = baru;
            gambar(now, s, layar);
        }
        if (jam != null) jam.setText(now.format(DateTimeFormatter.ofPattern("HH:mm")));
        if (hitung != null) hitung.setText(String.format(java.util.Locale.ROOT, "%02d:%02d", s.sisa / 60, s.sisa % 60));
        if (pil != null) {
            Schedule.Next n = jadwal.next(now);
            pil.setText(n == null ? teks.getString(R.string.jadwal_belum)
                    : teks.getString(R.string.azan_dalam, namaSalat(n.prayer, n.at), Schedule.hms(java.time.Duration.between(now, n.at))));
        }
        if (isian != null && s.total > 0) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) isian.getLayoutParams();
            lp.width = Math.round(800 * k * (s.total - s.sisa) / (float) s.total);
            isian.setLayoutParams(lp);
        }
        if (slide != null) slide.tampil(latar, null);
    }

    private String namaSalat(Schedule.Prayer p, LocalDateTime pada) {
        if (p == Schedule.Prayer.DZUHUR && pada.getDayOfWeek() == DayOfWeek.FRIDAY) return teks.getString(R.string.jumat);
        return teks.getResources().getStringArray(R.array.salat)[p.ordinal()];
    }

    private void gambar(LocalDateTime now, MasjidJadwal.Keadaan s, int layar) {
        panggung = new FrameLayout(this);
        jam = hitung = pil = null;
        isian = null;
        slide = null;
        panggung.setBackgroundColor(s.fase == MasjidJadwal.Fase.SALAT ? Color.rgb(5, 13, 10) : HIJAU);
        setContentView(panggung);
        switch (s.fase) {
            case AZAN:
                mundur("الأذان", teks.getString(R.string.menuju_azan, namaSalat(s.salat, s.pada)),
                        teks.getString(R.string.pesan_azan));
                break;
            case IQOMAH:
                mundur("الإقامة", teks.getString(R.string.menuju_iqomah, namaSalat(s.salat, s.pada)),
                        teks.getString(R.string.pesan_iqomah));
                break;
            case SALAT:
                salat();
                break;
            case JUMAT:
                jumat(now, s);
                break;
            default:
                if (layar == 1) kas();
                else if (layar == 2) infak();
                else utama(now);
        }
    }

    private void utama(LocalDateTime now) {
        foto();
        tulis(data.nama.isEmpty() ? teks.getString(R.string.nama_masjid) : data.nama, 56, 26, 660, 52, 40, EMAS, 600, Gravity.START);
        tulis(data.alamat.isEmpty() ? teks.getString(R.string.isi_dari_hp) : data.alamat, 56, 80, 660, 30, 22, TEKS, 300, Gravity.START);
        tulis(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Bahasa.locale(this))), 724, 26, 500, 46, 30, TEKS, 500, Gravity.END);
        String[] bulan = teks.getResources().getStringArray(R.array.bulan_hijriah);
        tulis(Hijri.label(now.toLocalDate(), Hijri.saved(this), bulan), 724, 74, 500, 34, 24, EMAS, 400, Gravity.END);
        jam = tulis("", 0, 112, 1280, 190, 170, TEKS, 200, Gravity.CENTER_HORIZONTAL);

        Hijri.Hitung momen = Hijri.terdekat(now.toLocalDate(), Hijri.saved(this));
        if (momen != null && momen.hari > 0)
            momen(56, teks.getResources().getStringArray(R.array.momen)[momen.momen.ordinal()], momen.hari);
        int ramadan = Hijri.hariKeRamadan(now.toLocalDate(), Hijri.saved(this));
        if (ramadan > 0) momen(1004, teks.getString(R.string.ramadan), ramadan);

        kotak(350, 306, 580, 58, EMAS, 0, 29);
        pil = tulis("", 350, 306, 580, 58, 30, HIJAU, 600, Gravity.CENTER_HORIZONTAL);

        LocalTime[] x = jadwal.extras(now.toLocalDate()), t = jadwal.times(now.toLocalDate());
        if (x != null) {
            int[] nama = { R.string.imsak, R.string.terbit, R.string.dhuha };
            String[] arab = { "الإمساك", "الشروق", "الضحى" };
            for (int i = 0; i < 3; i++) {
                int left = 170 + i * 320;
                kotak(left, 378, 300, 50, Color.argb(230, 8, 30, 23), EMAS, 25);
                tulis(teks.getString(nama[i]), left + 24, 378, 96, 50, 22, EMAS, 500, Gravity.START);
                tulis(arab[i], left + 112, 378, 86, 50, 20, Color.rgb(183, 178, 164), 400, Gravity.CENTER_HORIZONTAL);
                tulis(x[i].toString(), left + 192, 378, 86, 50, 26, TEKS, 600, Gravity.END);
            }
        }
        Schedule.Next n = jadwal.next(now);
        MasjidJadwal.Atur a = MasjidSimpan.atur(this);
        boolean jumat = now.getDayOfWeek() == DayOfWeek.FRIDAY;
        for (Schedule.Prayer p : Schedule.Prayer.values()) {
            int i = p.ordinal(), left = 56 + i * 238;
            boolean sorot = n != null && n.prayer == p;
            View kartu = kotak(left, 440, 216, 208, sorot ? EMAS : ISI, EMAS, 0);
            GradientDrawable g = (GradientDrawable) kartu.getBackground();
            float r = 108 * k, b = 14 * k;
            g.setCornerRadii(new float[] { r, r, r, r, b, b, b, b });
            int warna = sorot ? HIJAU : TEKS;
            boolean kartuJumat = jumat && p == Schedule.Prayer.DZUHUR;
            tulis(ARAB[i], left, 456, 216, 44, 28, warna, 400, Gravity.CENTER_HORIZONTAL);
            tulis(kartuJumat ? teks.getString(R.string.jumat) : teks.getResources().getStringArray(R.array.salat)[i],
                    left, 504, 216, 36, 28, warna, 500, Gravity.CENTER_HORIZONTAL);
            tulis(t == null ? "--:--" : t[i].toString(), left, 540, 216, 70, 58, warna, 600, Gravity.CENTER_HORIZONTAL);
            if (!kartuJumat)
                tulis(teks.getString(R.string.iqomah_menit, a.iqomah(p)), left, 612, 216, 28, 18, sorot ? HIJAU : EMAS, 400,
                        Gravity.CENTER_HORIZONTAL);
        }
        kotak(0, 662, 1280, 58, EMAS, 0, 0);
        TextView jalan = tulis(data.teks.isEmpty() ? teks.getString(R.string.teks_jalan_bawaan) : data.teks,
                24, 662, 1232, 58, 24, HIJAU, 500, Gravity.START);
        jalan.setEllipsize(TextUtils.TruncateAt.MARQUEE);
        jalan.setMarqueeRepeatLimit(-1);
        jalan.setHorizontallyScrolling(true);
        jalan.setSelected(true);
    }

    private void momen(int left, String nama, int hari) {
        kotak(left, 146, 220, 132, ISI, EMAS, 16);
        tulis(nama, left + 6, 158, 208, 28, 20, EMAS, 500, Gravity.CENTER_HORIZONTAL);
        tulis(String.valueOf(hari), left, 188, 220, 56, 46, TEKS, 600, Gravity.CENTER_HORIZONTAL);
        tulis(teks.getString(R.string.hari_lagi), left, 244, 220, 26, 18, TEKS, 300, Gravity.CENTER_HORIZONTAL);
    }

    private void mundur(String arab, String judul, String pesan) {
        tulis(arab, 0, 78, 1280, 80, 54, EMAS, 700, Gravity.CENTER_HORIZONTAL);
        tulis(judul, 0, 162, 1280, 60, 42, TEKS, 400, Gravity.CENTER_HORIZONTAL);
        hitung = tulis("", 0, 232, 1280, 300, 250, TEKS, 200, Gravity.CENTER_HORIZONTAL);
        hitung.setFontFeatureSettings("tnum");
        kotak(240, 560, 800, 12, Color.argb(46, 246, 241, 228), 0, 6);
        isian = kotak(240, 560, 1, 12, EMAS, 0, 6);
        tulis(pesan, 40, 612, 1200, 46, 28, EMAS, 400, Gravity.CENTER_HORIZONTAL);
    }

    private void salat() {
        tulis("سَوُّوا صُفُوفَكُمْ", 0, 160, 1280, 110, 64, Color.rgb(184, 155, 98), 400, Gravity.CENTER_HORIZONTAL);
        tulis(teks.getString(R.string.luruskan_saf), 0, 300, 1280, 60, 40, Color.rgb(201, 196, 184), 300, Gravity.CENTER_HORIZONTAL);
        tulis(teks.getString(R.string.senyapkan_hp), 0, 376, 1280, 44, 28, Color.rgb(142, 138, 128), 300, Gravity.CENTER_HORIZONTAL);
        jam = tulis("", 980, 648, 260, 48, 34, Color.rgb(111, 108, 100), 300, Gravity.END);
    }

    private void jumat(LocalDateTime now, MasjidJadwal.Keadaan s) {
        foto();
        tulis("الجمعة", 0, 56, 1280, 96, 60, EMAS, 700, Gravity.CENTER_HORIZONTAL);
        tulis(teks.getString(R.string.salat_jumat, s.pada.toLocalTime().toString()), 0, 158, 1280, 54, 40, TEKS, 500,
                Gravity.CENTER_HORIZONTAL);
        String[] bulan = teks.getResources().getStringArray(R.array.bulan_hijriah);
        tulis(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Bahasa.locale(this))) + "  •  "
                + Hijri.label(now.toLocalDate(), Hijri.saved(this), bulan), 0, 214, 1280, 36, 24, EMAS, 400, Gravity.CENTER_HORIZONTAL);
        String[] peran = { teks.getString(R.string.khatib), teks.getString(R.string.imam), teks.getString(R.string.muazin) };
        String[] nama = { data.khatib, data.imam, data.muazin };
        for (int i = 0; i < 3; i++) {
            int left = 140 + i * 340;
            kotak(left, 296, 320, 150, ISI, EMAS, 16);
            tulis(peran[i], left, 318, 320, 32, 22, EMAS, 400, Gravity.CENTER_HORIZONTAL);
            tulis(nama[i].isEmpty() ? "-" : nama[i], left + 12, 366, 296, 52, 30, TEKS, 500, Gravity.CENTER_HORIZONTAL);
        }
        tulis(teks.getString(R.string.harap_tenang), 0, 512, 1280, 62, 44, TEKS, 600, Gravity.CENTER_HORIZONTAL);
        tulis(teks.getString(R.string.pesan_khutbah), 0, 586, 1280, 42, 26, EMAS, 300, Gravity.CENTER_HORIZONTAL);
    }

    private void kas() {
        tulis(teks.getString(R.string.laporan_kas), 64, 40, 800, 54, 42, EMAS, 600, Gravity.START);
        tulis(data.periode, 64, 96, 800, 32, 22, TEKS, 300, Gravity.START);
        jam = tulis("", 880, 50, 336, 48, 36, TEKS, 300, Gravity.END);
        String[] judul = { teks.getString(R.string.saldo_awal), teks.getString(R.string.pemasukan), teks.getString(R.string.pengeluaran) };
        long[] nilai = { data.saldoAwal, data.masuk(), data.keluar() };
        for (int i = 0; i < 3; i++) {
            int left = 64 + i * 390;
            kotak(left, 156, 372, 128, ISI, EMAS, 16);
            tulis(judul[i], left, 172, 372, 32, 22, EMAS, 400, Gravity.CENTER_HORIZONTAL);
            tulis(MasjidData.uang(data.mataUang, nilai[i]), left + 8, 212, 356, 56, 36, TEKS, 500, Gravity.CENTER_HORIZONTAL);
        }
        kotak(64, 306, 1152, 250, ISI, EMAS, 16);
        // Empat transaksi terakhir yang diisi.
        int awal = Math.max(0, data.transaksi.size() - 4);
        for (int i = awal; i < data.transaksi.size(); i++) {
            MasjidData.Transaksi t = data.transaksi.get(i);
            int top = 326 + (i - awal) * 54;
            tulis(t.ket, 96, top, 660, 48, 28, TEKS, 300, Gravity.START);
            tulis((t.jumlah < 0 ? "− " : "+ ") + MasjidData.uang(data.mataUang, Math.abs(t.jumlah)), 784, top, 400, 48, 28,
                    t.jumlah < 0 ? EMAS : TEKS, 500, Gravity.END);
        }
        kotak(64, 578, 1152, 100, EMAS, 0, 16);
        tulis(teks.getString(R.string.saldo_akhir), 96, 578, 500, 100, 34, HIJAU, 500, Gravity.START);
        tulis(MasjidData.uang(data.mataUang, data.saldoAkhir()), 584, 578, 600, 100, 52, HIJAU, 600, Gravity.END);
    }

    private void infak() {
        tulis(teks.getString(R.string.infak_sedekah), 0, 40, 1280, 56, 42, EMAS, 600, Gravity.CENTER_HORIZONTAL);
        tulis(data.nama, 0, 98, 1280, 32, 22, TEKS, 300, Gravity.CENTER_HORIZONTAL);
        kotak(152, 160, 440, 496, TEKS, 0, 16);
        ImageView qris = new ImageView(this);
        qris.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Bitmap b = gambarKecil(MasjidSimpan.qris(this).getPath());
        if (b != null) qris.setImageBitmap(b);
        letak(qris, 182, 176, 380, 396);
        tulis(teks.getString(b == null ? R.string.foto_qris : R.string.pindai_infak), 152, 582, 440, 48, 28, HIJAU, 600,
                Gravity.CENTER_HORIZONTAL);
        kotak(640, 160, 488, 496, ISI, EMAS, 16);
        tulis(teks.getString(R.string.transfer_rekening), 680, 196, 408, 36, 26, EMAS, 400, Gravity.START);
        tulis(data.bank, 680, 272, 408, 46, 34, TEKS, 500, Gravity.START);
        tulis(data.rekening, 680, 330, 432, 72, 44, TEKS, 300, Gravity.START);
        if (!data.atasNama.isEmpty()) tulis(teks.getString(R.string.atas_nama, data.atasNama), 680, 414, 408, 42, 24, TEKS, 300, Gravity.START);
        tulis(teks.getString(R.string.amal_jariyah), 680, 540, 408, 36, 24, EMAS, 400, Gravity.START);
        tulis("جَزَاكُمُ اللهُ خَيْرًا", 680, 582, 408, 48, 26, TEKS, 400, Gravity.START);
    }

    private static Bitmap gambarKecil(String path) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, o);
        if (o.outWidth <= 0) return null;
        o.inSampleSize = 1;
        while (Math.max(o.outWidth, o.outHeight) / (o.inSampleSize * 2) >= 800) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(path, o);
    }

    private void foto() {
        latar = new ImageView(this);
        latar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        panggung.addView(latar, new FrameLayout.LayoutParams(-1, -1));
        View teduh = new View(this);
        teduh.setBackgroundColor(Color.argb(214, 8, 30, 23));
        panggung.addView(teduh, new FrameLayout.LayoutParams(-1, -1));
        slide = new Slide(this);
    }

    private <V extends View> V letak(V v, int left, int top, int lebar, int tinggi) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.round(lebar * k), Math.round(tinggi * k));
        lp.leftMargin = Math.round(left * k);
        lp.topMargin = Math.round(top * k);
        panggung.addView(v, lp);
        return v;
    }

    private View kotak(int left, int top, int lebar, int tinggi, int isi, int garis, int sudut) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(isi);
        g.setCornerRadius(sudut * k);
        if (garis != 0) g.setStroke(Math.round(2 * k), garis);
        View v = new View(this);
        v.setBackground(g);
        return letak(v, left, top, lebar, tinggi);
    }

    private TextView tulis(String isi, int left, int top, int lebar, int tinggi, int ukuran, int warna, int tebal, int arah) {
        TextView t = new TextView(this);
        t.setTypeface(getResources().getFont(R.font.outfit));
        t.setFontVariationSettings("'wght' " + tebal);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, ukuran * k);
        t.setTextColor(warna);
        t.setText(isi);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setIncludeFontPadding(false);
        t.setGravity(arah | Gravity.CENTER_VERTICAL);
        return letak(t, left, top, lebar, tinggi);
    }
}
