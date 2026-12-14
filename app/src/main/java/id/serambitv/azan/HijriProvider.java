package id.serambitv.azan;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

import java.time.LocalDate;

/** Tanggal Hijriah hari ini untuk menu utama, agar koreksinya cukup diatur di satu tempat. */
public class HijriProvider extends ContentProvider {
    @Override public boolean onCreate() {
        return true;
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String order) {
        MatrixCursor c = new MatrixCursor(new String[] { "label" });
        LocalDate today = LocalDate.now(Kemenag.zone(Updater.prefs(getContext()).getString("prov", "")));
        android.content.res.Resources r = Bahasa.wrap(getContext()).getResources();
        c.addRow(new Object[] { Hijri.full(today, Hijri.saved(getContext()),
                r.getStringArray(R.array.hari_islam), r.getStringArray(R.array.bulan_hijriah)) });
        return c;
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] args) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) { return 0; }
}