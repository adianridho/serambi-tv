package id.serambitv.azan;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/** Isi pembaruan.json di repo: versi aplikasi, koreksi Hijriah, dan ralat jadwal. TV yang menariknya. */
final class Pembaruan {
    int versiKode;
    String versiNama = "";
    /** Alamat APK, hanya bila dari rilis repo sendiri dan disertai sidik SHA-256. */
    String apk;
    String sha256;
    final Map<String, Integer> hijriah = new HashMap<>();
    private JSONObject jadwal = new JSONObject();

    static String alamat(String repo) {
        return "https://raw.githubusercontent.com/" + repo + "/main/pembaruan/pembaruan.json";
    }

    static Pembaruan baca(String json, String repo) {
        try {
            JSONObject o = new JSONObject(json);
            Pembaruan p = new Pembaruan();
            p.versiKode = o.optInt("versiKode");
            p.versiNama = o.optString("versiNama");
            String apk = o.optString("apk"), sha = o.optString("sha256").toLowerCase(java.util.Locale.ROOT);
            if (apk.startsWith("https://github.com/" + repo + "/releases/download/") && sha.matches("[0-9a-f]{64}")) {
                p.apk = apk;
                p.sha256 = sha;
            }
            JSONObject h = o.optJSONObject("hijriah");
            if (h != null) for (Iterator<String> i = h.keys(); i.hasNext(); ) {
                String negara = i.next();
                int geser = h.optInt(negara, 99);
                if (Math.abs(geser) <= 2) p.hijriah.put(negara, geser);
            }
            JSONObject j = o.optJSONObject("jadwal");
            if (j != null) p.jadwal = j;
            return p;
        } catch (JSONException e) {
            return null;
        }
    }

    /** Baris jadwal ralat untuk satu wilayah (tanda "NEGARA|wilayah"); baris kacau dibuang. */
    List<String> jadwal(String tanda) {
        List<String> baik = new ArrayList<>();
        JSONArray a = jadwal.optJSONArray(tanda);
        if (a == null) return baik;
        for (int i = 0; i < Math.min(a.length(), 800); i++) {
            String baris = a.optString(i);
            if (!baris.matches("\\d{4}-\\d\\d-\\d\\d(,\\d\\d:\\d\\d){5}((,\\d\\d:\\d\\d){3})?")) continue;
            try {
                // betulkan() membuang hari yang urutan waktunya kacau.
                baik.addAll(SumberJadwal.betulkan(java.util.Collections.singletonList(baris)));
            } catch (java.time.DateTimeException ignored) {
                // tanggal atau jam mustahil
            }
        }
        return baik;
    }

    static String sha256(byte[] data) {
        return hex(digest().digest(data));
    }

    static MessageDigest digest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    static String hex(byte[] b) {
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format(java.util.Locale.ROOT, "%02x", x & 255));
        return s.toString();
    }
}
