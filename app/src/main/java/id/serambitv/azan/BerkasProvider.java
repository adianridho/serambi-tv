package id.serambitv.azan;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.List;

/**
 * Pintu bagi skrip pemasang untuk menaruh rekaman azan dan catatan pemulihan. Pada sebagian TV Android 11,
 * adb tidak boleh menulis langsung ke folder aplikasi. Hanya shell adb (izin DUMP) yang boleh memakainya:
 * content write --uri content://id.serambitv.azan.berkas/adzan/nama.mp3
 */
public class BerkasProvider extends ContentProvider {
    /** Letak berkas di folder aplikasi, atau null bila tujuannya bukan yang diizinkan. */
    static String tujuan(List<String> s) {
        int n = s.size();
        if (n == 1 && s.get(0).equals(Pulihkan.BERKAS)) return Pulihkan.BERKAS;
        if (n < 2 || n > 3 || !s.get(0).equals("adzan") || n == 3 && !s.get(1).equals("subuh")) return null;
        String nama = s.get(n - 1);
        if (nama.startsWith(".") || nama.length() > 120 || !nama.matches("(?i)[^/\\\\\\p{Cntrl}]+\\.mp3")) return null;
        return String.join("/", s);
    }

    @Override public boolean onCreate() {
        return true;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        String letak = tujuan(uri.getPathSegments());
        if (letak == null) throw new FileNotFoundException("tidak diizinkan");
        File f = letak.startsWith("adzan/") ? new File(MainActivity.soundRoot(getContext()), letak.substring(6))
                : new File(getContext().getExternalFilesDir(null), letak);
        // Catatan pemulihan dibaca lagi oleh pemasang dari komputer atau folder lain.
        if (mode.equals("r") && letak.equals(Pulihkan.BERKAS)) return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
        if (!mode.startsWith("w")) throw new FileNotFoundException("tidak diizinkan");
        MainActivity.siapkanFolder(getContext());
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_WRITE_ONLY
                | ParcelFileDescriptor.MODE_CREATE | ParcelFileDescriptor.MODE_TRUNCATE);
    }

    /** Daftar berkas yang sudah ada, agar pemasang bisa memastikan salinannya utuh. */
    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String order) {
        MatrixCursor c = new MatrixCursor(new String[] { "ukuran", "letak" });
        File suara = MainActivity.soundRoot(getContext());
        tambah(c, getContext().getExternalFilesDir(null), "");
        tambah(c, suara, "adzan/");
        tambah(c, new File(suara, "subuh"), "adzan/subuh/");
        return c;
    }

    private static void tambah(MatrixCursor c, File folder, String awalan) {
        File[] isi = folder.listFiles(File::isFile);
        if (isi != null) for (File f : isi) c.addRow(new Object[] { f.length(), awalan + f.getName() });
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] args) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) { return 0; }
}
