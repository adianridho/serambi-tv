package id.serambitv.azan;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.TreeMap;

/** Jadwal resmi Malaysia, Singapura, dan Brunei, diubah ke baris CSV yang sama dengan Indonesia. */
final class SumberJadwal {
    private static final String JAKIM = "https://www.e-solat.gov.my/index.php?r=esolatApi/takwimsolat";
    private static final String MUIS = "https://data.gov.sg/api/action/datastore_search"
            + "?resource_id=d_a6a206cba471fe04b62dd886ef5eaf22&limit=800&sort=Date%20desc";
    private static final String MORA = "https://www.mora.gov.bn/wp-admin/admin-ajax.php"
            + "?action=ninja_tables_dt_public&table_id=1249&draw=1&start=0&length=8000";
    private static final String KHGT = "https://api-khgt.muhammadiyah.or.id/api/sholat/";
    private static final String[][] BULAN = { { "Jan" }, { "Feb" }, { "Mac", "Mar" }, { "Apr" }, { "Mei", "May" }, { "Jun" },
            { "Jul" }, { "Ogo", "Aug" }, { "Sep" }, { "Okt", "Oct" }, { "Nov" }, { "Dis", "Dec" } };

    static List<String> jakim(String json) throws JSONException {
        return jakim(json, new HashMap<>());
    }

    /** Juga mengisi {@code hijriah} dengan tanggal Hijriah resmi tiap hari. */
    static List<String> jakim(String json, Map<LocalDate, int[]> hijriah) throws JSONException {
        TreeMap<String, String> hari = new TreeMap<>();
        // Tahun yang belum terbit dibalas dengan objek, bukan daftar.
        JSONArray a = new JSONObject(json).optJSONArray("prayerTime");
        if (a == null) return new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            String tgl = tanggalJakim(o.getString("date"));
            if (tgl == null) continue;
            StringBuilder b = new StringBuilder(tgl);
            for (String k : new String[] { "fajr", "dhuhr", "asr", "maghrib", "isha", "imsak", "syuruk", "dhuha" })
                b.append(',').append(o.getString(k).substring(0, 5));
            hari.put(tgl, b.toString());
            String[] h = o.optString("hijri").split("-");
            if (h.length == 3 && (h[0] + h[1] + h[2]).matches("\\d{8}"))
                hijriah.put(LocalDate.parse(tgl), new int[] { Integer.parseInt(h[0]), Integer.parseInt(h[1]), Integer.parseInt(h[2]) });
        }
        return new ArrayList<>(hari.values());
    }

    private static String tanggalJakim(String s) {
        String[] f = s.split("-");
        if (f.length != 3) return null;
        for (int m = 0; m < 12; m++)
            for (String n : BULAN[m])
                if (n.equalsIgnoreCase(f[1])) return String.format(Locale.ROOT, "%s-%02d-%s", f[2], m + 1, f[0]);
        return null;
    }

    static List<String> muis(String json) throws JSONException {
        TreeMap<String, String> hari = new TreeMap<>();
        JSONArray a = new JSONObject(json).getJSONObject("result").getJSONArray("records");
        String[] kolom = { "Subuh", "Zohor", "Asar", "Maghrib", "Isyak" };
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            StringBuilder b = new StringBuilder(o.getString("Date"));
            boolean sah = true;
            for (int k = 0; k < 5; k++) {
                LocalTime t = jam(o.optString(kolom[k]), k);
                if (t == null) sah = false;
                else b.append(',').append(t);
            }
            if (sah) hari.put(o.getString("Date"), b.toString());
        }
        return new ArrayList<>(hari.values());
    }

    static List<String> brunei(String json, int selisih) throws JSONException {
        return brunei(json, selisih, new HashMap<>());
    }

    static List<String> brunei(String json, int selisih, Map<LocalDate, int[]> hijriah) throws JSONException {
        TreeMap<String, String> hari = new TreeMap<>();
        JSONArray a = new JSONObject(json).getJSONArray("data");
        // Urutan CSV: lima waktu azan, lalu imsak, terbit, dhuha.
        String[] kolom = { "suboh", "zohor", "asar", "maghrib", "isyak", "imsak", "syuruk", "doha" };
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            String tgl = o.optString("date");
            if (!tgl.matches("\\d{4}-\\d{2}-\\d{2}")) continue;
            int[] h = Kalender.baca(o.optString("tarikh"));
            if (h != null) hijriah.put(LocalDate.parse(tgl), h);
            StringBuilder b = new StringBuilder(tgl);
            boolean sah = true;
            for (int k = 0; k < kolom.length; k++) {
                LocalTime t = jam(o.optString(kolom[k]), k < 5 ? k : 0);
                if (t == null) sah = false;
                else b.append(',').append(t.plusMinutes(selisih));
            }
            if (sah) hari.put(tgl, b.toString());
        }
        return new ArrayList<>(hari.values());
    }

    // waktu: 0 subuh (pagi), 1 zohor, 2 asar, 3 maghrib, 4 isya. Menerima "4.41" maupun "16:42".
    private static LocalTime jam(String s, int waktu) {
        String[] f = s.trim().split("[.:]");
        if (f.length < 2) return null;
        try {
            int h = Integer.parseInt(f[0].trim()), m = Integer.parseInt(f[1].trim());
            if (waktu >= 2 && h < 12 || waktu == 1 && h < 10) h += 12;
            return LocalTime.of(h, m);
        } catch (NumberFormatException | DateTimeException e) {
            return null;
        }
    }

    /**
     * Salah ketik pada data resmi: satu hari yang jauh berbeda dari kemarin dan besok (yang saling
     * berdekatan) diganti rata-rata keduanya. Hari yang urutan waktunya kacau dibuang.
     */
    static List<String> betulkan(List<String> baris) {
        List<String[]> data = new ArrayList<>();
        for (String s : baris) data.add(s.split(","));
        List<String> hasil = new ArrayList<>();
        for (int i = 0; i < data.size(); i++) {
            String[] f = data.get(i).clone();
            if (i > 0 && i + 1 < data.size() && berurutan(data.get(i - 1), f) && berurutan(f, data.get(i + 1))) {
                for (int k = 1; k < f.length; k++) {
                    int p = menit(data.get(i - 1)[k]), c = menit(f[k]), n = menit(data.get(i + 1)[k]);
                    if (Math.abs(p - n) <= 3 && Math.abs(c - p) >= 4 && Math.abs(c - n) >= 4)
                        f[k] = LocalTime.ofSecondOfDay((p + n + 1) / 2 * 60L).toString();
                }
            }
            if (urut(f)) hasil.add(String.join(",", f));
        }
        return hasil;
    }

    private static boolean berurutan(String[] a, String[] b) {
        return a.length == b.length && ChronoUnit.DAYS.between(LocalDate.parse(a[0]), LocalDate.parse(b[0])) == 1;
    }

    private static int menit(String s) {
        return LocalTime.parse(s).toSecondOfDay() / 60;
    }

    private static boolean urut(String[] f) {
        for (int k = 2; k <= 5; k++) if (menit(f[k]) <= menit(f[k - 1])) return false;
        // imsak < subuh < terbit < dhuha < dzuhur
        return f.length != 9 || menit(f[6]) < menit(f[1]) && menit(f[1]) < menit(f[7]) && menit(f[7]) < menit(f[8])
                && menit(f[8]) < menit(f[2]);
    }

    /** Jadwal Muhammadiyah dari API KHGT, format CSV yang sama. */
    static List<String> khgt(String json) throws JSONException {
        TreeMap<String, String> hari = new TreeMap<>();
        JSONArray a = new JSONObject(json).getJSONObject("data").getJSONArray("schedules");
        String[] kolom = { "subuh", "dzuhur", "ashar", "maghrib", "isya", "imsak", "terbit", "dhuha" };
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            String tgl = o.getString("date");
            if (!tgl.matches("\\d{4}-\\d{2}-\\d{2}")) continue;
            StringBuilder b = new StringBuilder(tgl);
            boolean sah = true;
            for (String k : kolom) {
                String t = o.optString(k);
                if (!t.matches("\\d\\d:\\d\\d")) sah = false;
                else b.append(',').append(t);
            }
            if (sah) hari.put(tgl, b.toString());
        }
        return new ArrayList<>(hari.values());
    }

    /** { lintang, bujur } hasil pencarian wilayah pertama yang berada di Indonesia. */
    static double[] titikKhgt(String json) throws JSONException {
        JSONArray a = new JSONObject(json).getJSONArray("data");
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            if (o.getString("name").endsWith("Indonesia")) return new double[] { o.getDouble("lat"), o.getDouble("lng") };
        }
        throw new JSONException("wilayah tidak ditemukan di KHGT");
    }

    static List<String> unduhKhgt(String kota, LocalDate today) throws IOException, JSONException {
        String cari = kota.replaceFirst("^(KOTA|KAB\\.)\\s+", "");
        double[] titik = titikKhgt(ambil(KHGT + "search", new JSONObject().put("q", cari + ", Indonesia").toString()));
        List<String> hasil = new ArrayList<>();
        for (int i = 0; i <= 2; i++) {
            JSONObject minta = new JSONObject().put("lat", titik[0]).put("lng", titik[1])
                    .put("mode", "monthly_masehi").put("date", today.withDayOfMonth(1).plusMonths(i).toString())
                    .put("engine", "default");
            try {
                hasil.addAll(khgt(ambil(KHGT + "schedule", minta.toString())));
            } catch (IOException | JSONException belum) {
                if (i == 0) throw belum;
                android.util.Log.w(WatchService.TAG, "bulan berikutnya belum terunduh", belum);
            }
        }
        return hasil;
    }

    static List<String> unduhMalaysia(String zona, LocalDate today, Map<LocalDate, int[]> hijriah)
            throws IOException, JSONException {
        String z = "&zone=" + URLEncoder.encode(zona, "UTF-8");
        List<String> hasil = jakim(ambil(JAKIM + "&period=year" + z, null), hijriah);
        // Menjelang akhir tahun, ikut ambil awal tahun depan bila sudah terbit.
        if (today.getMonthValue() >= 11) {
            int t = today.getYear() + 1;
            try {
                hasil.addAll(jakim(ambil(JAKIM + "&period=duration" + z, "datestart=" + t + "-01-01&dateend=" + t + "-03-31"), hijriah));
            } catch (IOException | JSONException belum) {
                android.util.Log.w(WatchService.TAG, "tahun depan belum terunduh", belum);
            }
        }
        return hasil;
    }

    static List<String> unduhSingapura() throws IOException, JSONException {
        return muis(ambil(MUIS, null));
    }

    static List<String> unduhBrunei(String distrik, Map<LocalDate, int[]> hijriah) throws IOException, JSONException {
        return brunei(ambil(MORA, null), Negara.selisihBrunei(distrik), hijriah);
    }

    private static String ambil(String url, String post) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(60000);
        c.setRequestProperty("Accept", "application/json");
        try {
            if (post != null) {
                if (post.startsWith("{")) c.setRequestProperty("Content-Type", "application/json");
                c.setDoOutput(true);
                c.getOutputStream().write(post.getBytes(StandardCharsets.UTF_8));
            }
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                for (int n; (n = in.read(buf)) > 0; ) {
                    out.write(buf, 0, n);
                    if (out.size() > 8 * 1024 * 1024) throw new IOException("balasan terlalu besar");
                }
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
        } finally {
            c.disconnect();
        }
    }
}
