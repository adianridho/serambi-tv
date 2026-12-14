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
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Jadwal salat dari situs Bimas Islam Kemenag. Ini jalur yang dipakai situsnya
 * sendiri, bukan API resmi berdokumen, dan id wilayahnya berubah tiap permintaan.
 */
final class Kemenag {
    private static final String BASE = "https://bimasislam.kemenag.go.id/api/sihat/";

    static final class Item {
        final String id, name;
        Item(String id, String name) { this.id = id; this.name = name; }
    }

    static List<Item> parseList(String json) throws JSONException {
        JSONArray data = new JSONObject(json).getJSONArray("data");
        List<Item> out = new ArrayList<>();
        for (int i = 0; i < data.length(); i++) {
            JSONObject o = data.getJSONObject(i);
            if (!o.getString("name").trim().equalsIgnoreCase("PUSAT")) out.add(new Item(o.getString("id"), o.getString("name")));
        }
        return out;
    }

    static List<String> parseMonth(String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        if (root.optInt("status") != 1) throw new JSONException("status bukan 1");
        JSONObject data = root.getJSONObject("data");
        TreeMap<String, String> days = new TreeMap<>();
        for (Iterator<String> it = data.keys(); it.hasNext(); ) {
            String date = it.next();
            JSONObject d = data.getJSONObject(date);
            days.put(date, date + "," + d.getString("subuh") + "," + d.getString("dzuhur") + ","
                    + d.getString("ashar") + "," + d.getString("maghrib") + "," + d.getString("isya") + extras(d));
        }
        return new ArrayList<>(days.values());
    }

    /** ",imsak,terbit,dhuha", atau kosong bila salah satunya tidak dikirim. */
    private static String extras(JSONObject d) {
        String imsak = d.optString("imsak"), terbit = d.optString("terbit"), dhuha = d.optString("dhuha");
        if (imsak.isEmpty() || terbit.isEmpty() || dhuha.isEmpty()) return "";
        return "," + imsak + "," + terbit + "," + dhuha;
    }

    /** Gabungkan jadwal lama dengan yang baru; tanggal lewat dibuang. */
    static String merge(String oldCsv, List<String> fresh, LocalDate today) {
        TreeMap<String, String> days = new TreeMap<>();
        String min = today.minusDays(1).toString();
        for (String line : oldCsv.split("\n")) add(days, line, min);
        for (String line : fresh) add(days, line, min);
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, String> e : days.entrySet()) out.append(e.getValue()).append('\n');
        return out.toString();
    }

    private static void add(TreeMap<String, String> days, String line, String min) {
        int comma = line.indexOf(',');
        if (comma != 10) return;
        String date = line.substring(0, comma);
        if (date.compareTo(min) >= 0) days.put(date, line.trim());
    }

    static ZoneId zone(String province) {
        String p = province.toUpperCase(java.util.Locale.ROOT);
        if (p.matches(".*(MALUKU|PAPUA).*")) return ZoneId.of("Asia/Jayapura");
        if (p.matches(".*(BALI|NUSA TENGGARA|KALIMANTAN (SELATAN|TIMUR|UTARA)|SULAWESI|GORONTALO).*")) {
            return ZoneId.of("Asia/Makassar");
        }
        return ZoneId.of("Asia/Jakarta");
    }

    static List<Item> provinces() throws IOException, JSONException {
        return parseList(get("provinsi"));
    }

    static List<Item> cities(String provinceId) throws IOException, JSONException {
        return parseList(get("kabko?prov=" + enc(provinceId)));
    }

    static List<String> month(String provinceId, String cityId, YearMonth m) throws IOException, JSONException {
        return parseMonth(get("jadwal?prov=" + enc(provinceId) + "&kabko=" + enc(cityId)
                + "&thn=" + m.getYear() + "&bln=" + String.format(java.util.Locale.ROOT, "%02d", m.getMonthValue())));
    }

    static Item find(List<Item> items, String name) throws IOException {
        for (Item i : items) if (i.name.equals(name)) return i;
        throw new IOException("wilayah tidak ditemukan: " + name);
    }

    private static String enc(String s) throws IOException {
        return URLEncoder.encode(s, "UTF-8");
    }

    private static String get(String path) throws IOException {
        IOException last = null;
        for (int i = 0; i < 3; i++) {
            try {
                return fetch(path);
            } catch (IOException e) {
                last = e;
            }
        }
        throw last;
    }

    private static String fetch(String path) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(BASE + path).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestProperty("Accept", "application/json");
        // Di TV, balasan gzip dari server ini putus di tengah.
        c.setRequestProperty("Accept-Encoding", "identity");
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            c.disconnect();
        }
    }
}
