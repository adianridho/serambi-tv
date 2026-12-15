package id.serambitv.azan;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;

/**
 * Layar yang tampil di TV selama skrip pemasang bekerja. Hanya shell adb (izin DUMP) yang boleh membukanya:
 * am start -n id.serambitv.azan/.PersiapanActivity --ei langkah 2
 */
public class PersiapanActivity extends Activity {
    // Bila skrip berhenti di tengah jalan, layar ini tidak boleh tinggal selamanya.
    private static final long BATAS_MS = 15 * 60_000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tutup = this::finish;
    private Gambar gambar;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        // Skrip menyalin rekaman azan ke folder ini; harus dibuat aplikasi sendiri.
        MainActivity.siapkanFolder(this);
        gambar = new Gambar(this);
        gambar.langkah = Persiapan.langkah(getIntent().getIntExtra("langkah", 1));
        setContentView(gambar);
        handler.postDelayed(tutup, BATAS_MS);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        gambar.langkah = Persiapan.langkah(intent.getIntExtra("langkah", gambar.langkah));
        gambar.invalidate();
        handler.removeCallbacks(tutup);
        handler.postDelayed(tutup, BATAS_MS);
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(tutup);
        super.onDestroy();
    }

    /** Digambar di bidang 1280x720 seperti mockup, lalu diskalakan ke layar. Geraknya memakai jam sendiri. */
    private static final class Gambar extends View {
        private static final int LATAR = 0xff0f2a22, KREM = 0xfff5efe0, EMAS = 0xffe3b75c, JALUR = 0xff1e4236,
                SUDAH = 0xff8fd3a8, BELUM = 0xff7f978c, CATATAN = 0xffa9bfb4;

        int langkah = 1;
        private final long mulai = SystemClock.uptimeMillis();
        private final Paint cat = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path atap = new Path(), huruf = new Path(), potongan = new Path();
        private final PathMeasure ukur;
        private final String judul, selesai, jangan;
        private final String[] nama;

        Gambar(Context c) {
            super(c);
            Context teks = Bahasa.wrap(c);
            judul = teks.getString(R.string.siap_judul);
            selesai = teks.getString(R.string.siap_selesai);
            jangan = teks.getString(R.string.siap_jangan);
            nama = teks.getResources().getStringArray(R.array.siap_langkah);
            cat.setTypeface(c.getResources().getFont(R.font.outfit));

            atap.moveTo(50, 4);
            atap.cubicTo(62, 20, 78, 30, 97, 35);
            atap.quadTo(99, 45, 90, 45);
            atap.cubicTo(73, 41, 61, 34, 50, 24);
            atap.cubicTo(39, 34, 27, 41, 10, 45);
            atap.quadTo(1, 45, 3, 35);
            atap.cubicTo(22, 30, 38, 20, 50, 4);
            atap.close();
            huruf.moveTo(66, 47);
            huruf.cubicTo(60, 38, 34, 38, 34, 52);
            huruf.cubicTo(34, 66, 67, 59, 67, 74);
            huruf.cubicTo(67, 90, 40, 90, 31, 80);
            ukur = new PathMeasure(huruf, false);
        }

        /** Melambat di ujung. */
        private static float halus(float t) {
            return 1 - (1 - t) * (1 - t) * (1 - t);
        }

        private void tulisan(Canvas c, String s, float x, float y, float ukuran, int warna, float alfa, int bobot) {
            cat.setStyle(Paint.Style.FILL);
            cat.setFontVariationSettings("'wght' " + bobot);
            cat.setTextSize(ukuran);
            cat.setTextAlign(Paint.Align.CENTER);
            cat.setColor(warna);
            cat.setAlpha(Math.round(255 * alfa));
            // y adalah tengah baris.
            c.drawText(s, x, y - (cat.ascent() + cat.descent()) / 2, cat);
        }

        @Override protected void onDraw(Canvas c) {
            float detik = (SystemClock.uptimeMillis() - mulai) / 1000f;
            c.drawColor(LATAR);
            float k = Math.min(getWidth() / 1280f, getHeight() / 720f);
            c.translate((getWidth() - 1280 * k) / 2, (getHeight() - 720 * k) / 2);
            c.scale(k, k);
            logo(c, detik);

            float t = halus(Persiapan.maju(detik, 1.4f, 1.2f));
            tulisan(c, "Serambi TV", 640, 325 + 18 * (1 - t), 84, KREM, t, 700);

            cat.setStyle(Paint.Style.FILL);
            cat.setColor(JALUR);
            c.drawRoundRect(430, 398, 850, 402, 2, 2, cat);
            if (langkah < Persiapan.JUMLAH) {
                float kiri = 430 - 160 + (detik % 2.2f) / 2.2f * 680;
                cat.setColor(EMAS);
                if (kiri + 160 > 430 && kiri < 850) c.drawRect(Math.max(430, kiri), 398, Math.min(850, kiri + 160), 402, cat);
            } else {
                cat.setColor(SUDAH);
                c.drawRoundRect(430, 398, 850, 402, 2, 2, cat);
            }

            float u = halus(Persiapan.maju(detik, 2f, 1f));
            tulisan(c, langkah < Persiapan.JUMLAH ? judul : selesai, 640, 443 + 18 * (1 - u), 32, KREM, u, 400);
            daftar(c, detik);
            if (langkah < Persiapan.JUMLAH) tulisan(c, jangan, 640, 605, 22, CATATAN, 1, 400);
            postInvalidateOnAnimation();
        }

        private void logo(Canvas c, float detik) {
            c.save();
            c.translate(565, 103);
            c.scale(1.5f, 1.5f);
            float s = halus(Persiapan.maju(detik, 0, 1));
            if (s > 0) {
                potongan.reset();
                ukur.getSegment(0, ukur.getLength() * s, potongan, true);
                cat.setStyle(Paint.Style.STROKE);
                cat.setStrokeWidth(14);
                cat.setStrokeCap(Paint.Cap.ROUND);
                cat.setColor(KREM);
                c.drawPath(potongan, cat);
            }
            float a = halus(Persiapan.maju(detik, 0.7f, 1));
            c.translate(0, -34 * (1 - a));
            cat.setStyle(Paint.Style.FILL);
            cat.setColor(EMAS);
            cat.setAlpha(Math.round(255 * a));
            c.drawPath(atap, cat);
            c.restore();
        }

        private void daftar(Canvas c, float detik) {
            cat.setFontVariationSettings("'wght' 400");
            cat.setTextSize(24);
            float total = 40 * (nama.length - 1);
            for (String n : nama) total += 26 + cat.measureText(n);
            float kecil = Math.min(1f, 1200 / total);
            c.save();
            c.scale(kecil, kecil, 640, 525);
            float x = 640 - total / 2;
            // Berkedip halus antara 25% dan 100% tiap 1,2 detik.
            float kedip = 0.625f - 0.375f * (float) Math.cos(2 * Math.PI * detik / 1.2);
            for (int i = 0; i < nama.length; i++) {
                Persiapan.Status st = Persiapan.status(i, langkah);
                int warna = st == Persiapan.Status.SUDAH ? SUDAH : st == Persiapan.Status.KINI ? EMAS : BELUM;
                cat.setStyle(Paint.Style.FILL);
                cat.setColor(warna);
                if (st == Persiapan.Status.KINI) cat.setAlpha(Math.round(255 * kedip));
                c.drawCircle(x + 7, 525, 7, cat);
                cat.setTextSize(24);
                cat.setTextAlign(Paint.Align.LEFT);
                cat.setColor(warna);
                c.drawText(nama[i], x + 26, 525 - (cat.ascent() + cat.descent()) / 2, cat);
                x += 26 + cat.measureText(nama[i]) + 40;
            }
            c.restore();
        }
    }
}
