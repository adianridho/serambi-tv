package id.serambitv.azan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Garis waktu di beranda: matahari pada siang hari, bulan sabit pada malam hari. */
class GarisLangit extends View {
    private final Paint cat = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private int warna;
    private boolean siang = true;
    private float posisi;

    GarisLangit(Context c) {
        super(c);
        d = getResources().getDisplayMetrics().density;
    }

    void atur(boolean siang, float posisi, int warna) {
        this.siang = siang;
        this.posisi = posisi;
        this.warna = warna;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        float tepi = 14 * d, y = getHeight() / 2f, x = tepi + posisi * (getWidth() - 2 * tepi);
        cat.setStyle(Paint.Style.STROKE);
        cat.setStrokeWidth(3 * d);
        cat.setStrokeCap(Paint.Cap.ROUND);
        cat.setColor(warna);
        cat.setAlpha(70);
        canvas.drawLine(0, y, getWidth(), y, cat);
        cat.setAlpha(255);
        canvas.drawLine(0, y, x, y, cat);
        cat.setStyle(Paint.Style.FILL);
        if (siang) {
            canvas.drawCircle(x, y, 6 * d, cat);
            cat.setStrokeWidth(2 * d);
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                float c = (float) Math.cos(a), s = (float) Math.sin(a);
                canvas.drawLine(x + 8.5f * d * c, y + 8.5f * d * s, x + 11.5f * d * c, y + 11.5f * d * s, cat);
            }
        } else {
            Path bulan = new Path(), potong = new Path();
            bulan.addCircle(x, y, 10 * d, Path.Direction.CW);
            potong.addCircle(x + 5 * d, y - 3 * d, 9 * d, Path.Direction.CW);
            bulan.op(potong, Path.Op.DIFFERENCE);
            cat.setColor(0xFFF4EFD8);
            canvas.drawPath(bulan, cat);
        }
    }
}
