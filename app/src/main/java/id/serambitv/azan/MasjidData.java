package id.serambitv.azan;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Data masjid yang diisi pengurus lewat HP. Masukan dari luar, jadi dibatasi dan dibersihkan. */
final class MasjidData {
    static final int MAKS_TRANSAKSI = 20, MAKS_KUTIPAN = 20;
    private static final long MAKS_UANG = 1_000_000_000_000L;

    static final class Transaksi {
        final String ket;
        final long jumlah; // positif masuk, negatif keluar

        Transaksi(String ket, long jumlah) {
            this.ket = ket;
            this.jumlah = jumlah;
        }
    }

    /** Ayat atau hadis yang diisi pengurus sendiri. */
    static final class Kutipan {
        final String sumber, isi;
        final boolean aktif;

        Kutipan(String sumber, String isi, boolean aktif) {
            this.sumber = sumber;
            this.isi = isi;
            this.aktif = aktif;
        }
    }

    final List<Kutipan> kutipan = new ArrayList<>();
    boolean bawaan = true; // tayangkan ayat dan hadis bawaan

    List<Kutipan> kutipanAktif() {
        List<Kutipan> out = new ArrayList<>();
        for (Kutipan k : kutipan) if (k.aktif) out.add(k);
        return out;
    }

    /** Isian pengurus, ditambah satu bawaan yang berganti tiap menit. */
    List<Kutipan> kutipanTayang(List<Kutipan> daftar, long detik) {
        List<Kutipan> out = kutipanAktif();
        if (bawaan && !daftar.isEmpty()) out.add(daftar.get((int) (detik / 60 % daftar.size())));
        return out;
    }

    String nama = "", alamat = "", teks = "", periode = "", mataUang = "Rp";
    String bank = "", rekening = "", atasNama = "", khatib = "", imam = "", muazin = "";
    long saldoAwal;
    final List<Transaksi> transaksi = new ArrayList<>();

    /** null bila bukan data yang sah. */
    static MasjidData baca(String json) {
        try {
            JSONObject o = new JSONObject(json);
            MasjidData d = new MasjidData();
            d.nama = rapikan(o.optString("nama"), 60);
            d.alamat = rapikan(o.optString("alamat"), 90);
            d.teks = rapikan(o.optString("teks"), 400);
            d.periode = rapikan(o.optString("periode"), 40);
            String uang = rapikan(o.optString("mataUang"), 4);
            if (!uang.isEmpty()) d.mataUang = uang;
            d.bank = rapikan(o.optString("bank"), 40);
            d.rekening = rapikan(o.optString("rekening"), 30);
            d.atasNama = rapikan(o.optString("atasNama"), 60);
            d.khatib = rapikan(o.optString("khatib"), 40);
            d.imam = rapikan(o.optString("imam"), 40);
            d.muazin = rapikan(o.optString("muazin"), 40);
            d.saldoAwal = o.has("saldoAwal") ? angka(o, "saldoAwal") : 0;
            JSONArray t = o.optJSONArray("transaksi");
            if (t != null) {
                if (t.length() > MAKS_TRANSAKSI) return null;
                for (int i = 0; i < t.length(); i++) {
                    JSONObject x = t.getJSONObject(i);
                    d.transaksi.add(new Transaksi(rapikan(x.optString("ket"), 60), angka(x, "jumlah")));
                }
            }
            d.bawaan = o.optBoolean("bawaan", true);
            JSONArray q = o.optJSONArray("kutipan");
            if (q != null) {
                if (q.length() > MAKS_KUTIPAN) return null;
                for (int i = 0; i < q.length(); i++) {
                    JSONObject x = q.getJSONObject(i);
                    String isi = rapikan(x.optString("isi"), 300);
                    if (!isi.isEmpty()) d.kutipan.add(new Kutipan(rapikan(x.optString("sumber"), 40), isi, x.optBoolean("aktif", true)));
                }
            }
            return d;
        } catch (JSONException e) {
            return null;
        }
    }

    private static long angka(JSONObject o, String kunci) throws JSONException {
        Object v = o.get(kunci);
        if (!(v instanceof Number)) throw new JSONException("bukan angka");
        long n = ((Number) v).longValue();
        if (Math.abs(n) > MAKS_UANG) throw new JSONException("terlalu besar");
        return n;
    }

    // Satu baris saja, tanpa karakter kendali.
    private static String rapikan(String s, int maks) {
        String r = s.replaceAll("\\p{Cntrl}+", " ").trim();
        return r.length() <= maks ? r : r.substring(0, maks);
    }

    String json() {
        try {
            JSONArray t = new JSONArray();
            for (Transaksi x : transaksi) t.put(new JSONObject().put("ket", x.ket).put("jumlah", x.jumlah));
            JSONArray q = new JSONArray();
            for (Kutipan k : kutipan) q.put(new JSONObject().put("sumber", k.sumber).put("isi", k.isi).put("aktif", k.aktif));
            return new JSONObject().put("kutipan", q).put("bawaan", bawaan).put("nama", nama).put("alamat", alamat).put("teks", teks).put("periode", periode)
                    .put("mataUang", mataUang).put("bank", bank).put("rekening", rekening).put("atasNama", atasNama)
                    .put("khatib", khatib).put("imam", imam).put("muazin", muazin).put("saldoAwal", saldoAwal)
                    .put("transaksi", t).toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    long masuk() {
        long n = 0;
        for (Transaksi x : transaksi) if (x.jumlah > 0) n += x.jumlah;
        return n;
    }

    long keluar() {
        long n = 0;
        for (Transaksi x : transaksi) if (x.jumlah < 0) n -= x.jumlah;
        return n;
    }

    long saldoAkhir() {
        return saldoAwal + masuk() - keluar();
    }

    static String uang(String mataUang, long n) {
        String angka = String.valueOf(Math.abs(n)).replaceAll("\\B(?=(\\d{3})+$)", ".");
        return (n < 0 ? "-" : "") + mataUang + angka;
    }

    static boolean gambar(byte[] b) {
        return b.length >= 4 && (((b[0] & 255) == 0xFF && (b[1] & 255) == 0xD8 && (b[2] & 255) == 0xFF)
                || ((b[0] & 255) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'));
    }
}
