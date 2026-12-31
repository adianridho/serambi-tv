package id.serambitv.azan;

import android.widget.TextView;

/** Satu huruf (Outfit) untuk semua layar. Outfit adalah font variabel; tebalnya diatur di sini. */
final class Huruf {
    static void pakai(TextView t, int tebal) {
        t.setTypeface(t.getResources().getFont(R.font.outfit));
        t.setFontVariationSettings("'wght' " + tebal);
    }
}
