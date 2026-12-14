package id.serambitv.azan;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Slideshow foto latar beserta nama pembuatnya. Album kosong jatuh ke foto pemandangan. */
final class Slide {
    private final Context c;
    private final List<String> foto = new ArrayList<>();
    private final Map<String, String> kredit = new HashMap<>();
    private File album;
    private String folder;
    private String dipasang;

    Slide(Context c) {
        this.c = c;
        String id = Latar.saved(c);
        if ("album".equals(id)) {
            File dir = Latar.album(c);
            String[] isi = dir.list((d, n) -> n.toLowerCase(Locale.ROOT).matches(".*\\.(jpe?g|png)"));
            if (isi != null && isi.length > 0) {
                album = dir;
                Arrays.sort(isi);
                foto.addAll(Arrays.asList(isi));
                return;
            }
        }
        // Video yang belum ada di TV dan album kosong memakai foto.
        folder = "latar/" + ("masjid".equals(id) || "pemandangan".equals(id) ? id : Mode.saved(c) == Mode.UMUM ? "pemandangan" : "masjid");
        try {
            String[] isi = c.getAssets().list(folder);
            if (isi != null) foto.addAll(Arrays.asList(isi));
        } catch (IOException ignored) {
            // tanpa foto: latar polos
        }
        bacaKredit();
    }

    private void bacaKredit() {
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("latar/kredit.csv"), StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                String[] f = line.split("\\|", 2);
                if (f.length == 2) kredit.put(f[0], f[1]);
            }
        } catch (IOException ignored) {
            // tanpa kredit
        }
    }

    /** Pasang foto untuk saat ini; tidak mengurai ulang foto yang sama. */
    void tampil(ImageView gambar, TextView nama) {
        if (foto.isEmpty()) return;
        String f = foto.get(Latar.slide(System.currentTimeMillis(), Latar.detik(c), foto.size()));
        if (f.equals(dipasang)) return;
        dipasang = f;
        try (InputStream in = album != null ? new FileInputStream(new File(album, f)) : c.getAssets().open(folder + "/" + f)) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            // Foto besar milik sendiri diperkecil agar memori TV cukup.
            if (album != null) o.inSampleSize = sample(new File(album, f));
            gambar.setImageBitmap(BitmapFactory.decodeStream(in, null, o));
        } catch (IOException | OutOfMemoryError e) {
            gambar.setImageDrawable(null);
        }
        if (nama != null) nama.setText(album == null && kredit.containsKey(f) ? kredit.get(f) : "");
    }

    private static int sample(File f) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        int s = 1;
        while (o.outWidth / (s * 2) >= 1920 || o.outHeight / (s * 2) >= 1920) s *= 2;
        return s;
    }
}
