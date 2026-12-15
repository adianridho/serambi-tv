package id.serambitv.azan;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Ayat dan hadis bawaan (assets/kutipan.json, dibuat tools/kutipan.ps1 dari QuranEnc dan HadeethEnc). */
final class KutipanBawaan {
    static List<MasjidData.Kutipan> baca(String json, String kode) {
        List<MasjidData.Kutipan> out = new ArrayList<>();
        try {
            JSONObject o = new JSONObject(json);
            JSONArray a = o.has(kode) ? o.getJSONArray(kode) : o.getJSONArray("en");
            for (int i = 0; i < a.length(); i++) {
                JSONObject x = a.getJSONObject(i);
                out.add(new MasjidData.Kutipan(x.getString("sumber"), x.getString("isi"), true));
            }
        } catch (JSONException e) {
            out.clear();
        }
        return out;
    }

    /** Spasi di antara kata Arab dibuat tak terputus, agar gelar seperti "radhiyallahu anhu" utuh sebaris. */
    static String satukanArab(String s) {
        return s.replaceAll("(?<=[\\u0600-\\u06FF]) (?=[\\u0600-\\u06FF])", "\u00a0");
    }

    static List<MasjidData.Kutipan> muat(Context c) {
        try (InputStream in = c.getAssets().open("kutipan.json")) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
            return baca(b.toString("UTF-8"), Bahasa.kode(c));
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }
}