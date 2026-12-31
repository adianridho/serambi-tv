package id.serambitv.azan;

import android.content.Context;

import java.io.File;

/**
 * Folder di penyimpanan aplikasi. Sisa pemasangan lama bisa bukan milik aplikasi lagi dan tidak bisa
 * dipindah maupun dihapus, jadi dipakai nama berikutnya yang bisa ditulisi.
 */
final class Folder {
    static File di(Context c, String nama) {
        return pilih(c.getExternalFilesDir(null), nama);
    }

    static File pilih(File akar, String nama) {
        for (int i = 1; i <= 5; i++) {
            File f = new File(akar, i == 1 ? nama : nama + "-" + i);
            if ((f.isDirectory() || f.mkdirs()) && f.canRead() && f.canWrite()) return f;
        }
        return new File(akar, nama);
    }
}
