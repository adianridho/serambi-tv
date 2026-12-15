package id.serambitv.azan;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** Gambar di kartu pilih mode: digambar sendiri, tanpa foto. Kanvas rancangan 270 x 150. */
class GambarMode extends View {
    private final Mode mode;
    private final Paint cat = new Paint(Paint.ANTI_ALIAS_FLAG);

    GambarMode(Context c, Mode mode) {
        super(c);
        this.mode = mode;
    }

    @Override protected void onDraw(Canvas c) {
        c.scale(getWidth() / 270f, getHeight() / 150f);
        if (mode == Mode.UMUM) umum(c);
        else if (mode == Mode.MUSLIM) muslim(c);
        else masjid(c);
    }

    private void langit(Canvas c, int atas, int bawah) {
        cat.setShader(new LinearGradient(0, 0, 0, 150, atas, bawah, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, 270, 150, cat);
        cat.setShader(null);
    }

    private void bukit(Canvas c, int warna, float... t) {
        Path p = new Path();
        p.moveTo(0, 150);
        for (int i = 0; i < t.length; i += 2) p.lineTo(t[i], t[i + 1]);
        p.lineTo(270, 150);
        p.close();
        cat.setColor(warna);
        c.drawPath(p, cat);
    }

    private void umum(Canvas c) {
        langit(c, 0xFF23406E, 0xFFF2A457);
        cat.setColor(0x40FFE3A8);
        c.drawCircle(188, 78, 42, cat);
        cat.setColor(0xFFFFD98A);
        c.drawCircle(188, 78, 27, cat);
        bukit(c, 0xFF3D5A72, 0, 112, 60, 66, 108, 104, 164, 74, 270, 118);
        bukit(c, 0xFF1B2C40, 0, 128, 90, 100, 150, 126, 214, 108, 270, 132);
    }

    private void muslim(Canvas c) {
        langit(c, 0xFF071F1A, 0xFF1F7A5C);
        // Bulan sabit dan bintang.
        Path bulan = new Path(), potong = new Path();
        bulan.addCircle(196, 52, 32, Path.Direction.CW);
        potong.addCircle(212, 44, 29, Path.Direction.CW);
        bulan.op(potong, Path.Op.DIFFERENCE);
        cat.setColor(0xFFF0C66E);
        c.drawPath(bulan, cat);
        bintang(c, 222, 62, 9);
        cat.setColor(0x80F6F1E4);
        for (float[] b : new float[][] { { 36, 28 }, { 88, 46 }, { 126, 20 }, { 250, 24 }, { 60, 74 } }) c.drawCircle(b[0], b[1], 1.8f, cat);
        // Lengkung mihrab.
        cat.setStyle(Paint.Style.STROKE);
        cat.setStrokeWidth(3);
        cat.setColor(0xB3F0C66E);
        Path lengkung = new Path();
        lengkung.moveTo(46, 150);
        lengkung.lineTo(46, 104);
        lengkung.cubicTo(46, 78, 78, 76, 92, 54);
        lengkung.cubicTo(106, 76, 138, 78, 138, 104);
        lengkung.lineTo(138, 150);
        c.drawPath(lengkung, cat);
        cat.setStyle(Paint.Style.FILL);
    }

    private void bintang(Canvas c, float x, float y, float r) {
        Path p = new Path();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float j = i % 2 == 0 ? r : r * 0.45f;
            float px = x + j * (float) Math.cos(a), py = y + j * (float) Math.sin(a);
            if (i == 0) p.moveTo(px, py);
            else p.lineTo(px, py);
        }
        p.close();
        c.drawPath(p, cat);
    }

    private void masjid(Canvas c) {
        langit(c, 0xFF10193F, 0xFF2E8B7A);
        cat.setColor(0x33F0C66E);
        c.drawCircle(135, 90, 74, cat);
        cat.setColor(0xFF081512);
        // Dua menara.
        for (float x : new float[] { 42, 212 }) {
            c.drawRect(x, 48, x + 16, 150, cat);
            c.drawRect(x - 4, 70, x + 20, 76, cat);
            kubah(c, x + 8, 48, 9);
        }
        // Ruang utama dan kubah.
        c.drawRect(72, 106, 198, 150, cat);
        kubah(c, 135, 106, 46);
        kubah(c, 86, 110, 16);
        kubah(c, 184, 110, 16);
        // Pintu dan jendela menyala.
        cat.setColor(0xFFF0C66E);
        for (float[] j : new float[][] { { 135, 150, 13 }, { 100, 134, 6 }, { 170, 134, 6 } }) {
            c.drawRect(j[0] - j[2], j[1] - j[2] * 1.4f, j[0] + j[2], j[1], cat);
            c.drawArc(new RectF(j[0] - j[2], j[1] - j[2] * 2.4f, j[0] + j[2], j[1] - j[2] * 0.4f), 180, 180, true, cat);
        }
    }

    // Kubah bawang dengan puncak.
    private void kubah(Canvas c, float x, float dasar, float r) {
        Path p = new Path();
        p.moveTo(x - r, dasar);
        p.cubicTo(x - r * 1.25f, dasar - r * 0.8f, x - r * 0.35f, dasar - r, x, dasar - r * 1.5f);
        p.cubicTo(x + r * 0.35f, dasar - r, x + r * 1.25f, dasar - r * 0.8f, x + r, dasar);
        p.close();
        c.drawPath(p, cat);
        c.drawRect(x - 1, dasar - r * 1.5f - r * 0.35f, x + 1, dasar - r * 1.5f, cat);
    }
}
