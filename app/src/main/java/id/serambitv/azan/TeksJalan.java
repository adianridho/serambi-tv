package id.serambitv.azan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/**
 * Teks berjalan layar masjid. Marquee bawaan Android diam bila teksnya muat di layar,
 * jadi posisinya dihitung sendiri dari jam.
 */
class TeksJalan extends View {
    private final Paint cat = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String isi;
    private final float kecepatan;

    /** @param kecepatan piksel per detik. */
    TeksJalan(Context c, String isi, float ukuran, int warna, android.graphics.Typeface huruf, float kecepatan) {
        super(c);
        this.isi = isi.replace('\n', ' ');
        this.kecepatan = kecepatan;
        cat.setTextSize(ukuran);
        cat.setColor(warna);
        cat.setTypeface(huruf);
        cat.setFontVariationSettings("'wght' 500");
    }

    /** Tepi kiri teks: mulai di kanan layar, habis di kiri, lalu berulang. */
    static float posisi(long ms, float lebarTeks, float lebarLayar, float kecepatan) {
        double putaran = lebarTeks + lebarLayar;
        return (float) (lebarLayar - ms / 1000.0 * kecepatan % putaran);
    }

    @Override protected void onDraw(Canvas canvas) {
        float y = getHeight() / 2f - (cat.ascent() + cat.descent()) / 2f;
        canvas.drawText(isi, posisi(android.os.SystemClock.uptimeMillis(), cat.measureText(isi), getWidth(), kecepatan), y, cat);
        postInvalidateOnAnimation();
    }
}
