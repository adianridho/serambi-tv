package id.serambitv.azan;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Data masjid yang diisi pengurus lewat HP. Masukan dari luar, jadi dibatasi dan dibersihkan. */
final class MasjidData {
    static final int MAKS_TRANSAKSI = 20, MAKS_KUTIPAN = 20, MAKS_JADWAL = 12, MAKS_ISI = 150;
    static final int LAMA_MIN = 5, LAMA_MAKS = 120;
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

    /** Cara layar diredupkan: tetap tampil tetapi gelap, hanya jam samar, atau hitam seluruhnya. */
    enum Gaya { REDUP, JAM, GELAP }

    static final class Redup {
        final String nama;
        final boolean aktif;
        final Gaya gaya;
        /** Terang layar dalam persen, hanya untuk gaya REDUP. */
        final int terang;
        final Rentang rentang;

        Redup(String nama, boolean aktif, Gaya gaya, int terang, Rentang rentang) {
            this.nama = nama;
            this.aktif = aktif;
            this.gaya = gaya;
            this.terang = Math.max(5, Math.min(90, terang));
            this.rentang = rentang;
        }
    }

    /** Konten yang tayang pada satu rentang waktu, berurutan. */
    static final class Acara {
        final String nama;
        final boolean aktif;
        final Rentang rentang;
        final List<String> isi;
        /** Bunyikan video pada jadwal ini. */
        final boolean suara;

        Acara(String nama, boolean aktif, Rentang rentang, List<String> isi, boolean suara) {
            this.suara = suara;
            this.nama = nama;
            this.aktif = aktif;
            this.rentang = rentang;
            this.isi = isi;
        }
    }

    final List<Redup> redup = new ArrayList<>();
    /** false: berkas dari versi lama, setelan redupnya masih di preferensi. */
    boolean redupAda;
    final List<Acara> jadwal = new ArrayList<>();
    /** Mati: semua konten bergantian sepanjang hari. */
    boolean jadwalAktif;
    /** Selingi tiap konten dengan layar jadwal salat. */
    boolean selingi = true;
    boolean suaraVideo;
    /** Lama tayang gambar, kutipan, dan layar jadwal, dalam detik. */
    int lama = Tayang.DETIK;

    /** Redup yang berlaku sekarang; yang lebih atas di daftar didahulukan. */
    Redup redupKini(Schedule s, java.time.LocalDateTime now) {
        for (Redup r : redup) if (r.aktif && r.rentang.berlaku(s, now)) return r;
        return null;
    }

    /** Isi semua jadwal yang berlaku sekarang, tanpa pengulangan. */
    List<String> isiKini(Schedule s, java.time.LocalDateTime now) {
        List<String> out = new ArrayList<>();
        for (Acara a : jadwal) if (a.aktif && a.rentang.berlaku(s, now)) for (String i : a.isi) if (!out.contains(i)) out.add(i);
        return out;
    }

    /** Video ini dibunyikan bila salah satu jadwal yang sedang berlaku memintanya. */
    boolean bersuara(String isi, Schedule s, java.time.LocalDateTime now) {
        for (Acara a : jadwal) if (a.aktif && a.suara && a.isi.contains(isi) && a.rentang.berlaku(s, now)) return true;
        return false;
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
                    String isi = rapikan(x.optString("isi"), 400);
                    if (!isi.isEmpty()) d.kutipan.add(new Kutipan(rapikan(x.optString("sumber"), 60), isi, x.optBoolean("aktif", true)));
                }
            }
            JSONArray r = o.optJSONArray("redupJadwal");
            d.redupAda = r != null;
            if (r != null) {
                if (r.length() > MAKS_JADWAL) return null;
                for (int i = 0; i < r.length(); i++) {
                    JSONObject x = r.getJSONObject(i);
                    Gaya g = Gaya.JAM;
                    for (Gaya y : Gaya.values()) if (y.name().equals(x.optString("gaya"))) g = y;
                    d.redup.add(new Redup(rapikan(x.optString("nama"), 40), x.optBoolean("aktif", true), g, x.optInt("terang", 30), Rentang.baca(x)));
                }
            }
            JSONArray j = o.optJSONArray("jadwal");
            if (j != null) {
                if (j.length() > MAKS_JADWAL) return null;
                for (int i = 0; i < j.length(); i++) {
                    JSONObject x = j.getJSONObject(i);
                    JSONArray y = x.optJSONArray("isi");
                    List<String> isi = new ArrayList<>();
                    for (int n = 0; y != null && n < Math.min(MAKS_ISI, y.length()); n++)
                        if (Tayang.namaIsi(y.optString(n)) && !isi.contains(y.optString(n))) isi.add(y.optString(n));
                    d.jadwal.add(new Acara(rapikan(x.optString("nama"), 40), x.optBoolean("aktif", true), Rentang.baca(x), isi, x.optBoolean("suara", false)));
                }
            }
            d.jadwalAktif = o.optBoolean("jadwalAktif", false);
            d.selingi = o.optBoolean("selingi", true);
            d.suaraVideo = o.optBoolean("suaraVideo", false);
            d.lama = Math.max(LAMA_MIN, Math.min(LAMA_MAKS, o.optInt("lama", Tayang.DETIK)));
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
            JSONArray r = new JSONArray(), j = new JSONArray();
            for (Redup x : redup) r.put(x.rentang.json().put("nama", x.nama).put("aktif", x.aktif).put("gaya", x.gaya.name()).put("terang", x.terang));
            for (Acara x : jadwal) j.put(x.rentang.json().put("nama", x.nama).put("aktif", x.aktif).put("isi", new JSONArray(x.isi)).put("suara", x.suara));
            return new JSONObject().put("redupJadwal", r).put("jadwal", j).put("jadwalAktif", jadwalAktif).put("selingi", selingi)
                    .put("suaraVideo", suaraVideo).put("lama", lama).put("kutipan", q).put("bawaan", bawaan).put("nama", nama).put("alamat", alamat).put("teks", teks).put("periode", periode)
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

    /** Awal berkas MP4 atau MOV: ukuran kotak lalu "ftyp". */
    static boolean video(byte[] b) {
        return b.length >= 8 && b[4] == 'f' && b[5] == 't' && b[6] == 'y' && b[7] == 'p';
    }

    static boolean gambar(byte[] b) {
        return b.length >= 4 && (((b[0] & 255) == 0xFF && (b[1] & 255) == 0xD8 && (b[2] & 255) == 0xFF)
                || ((b[0] & 255) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'));
    }
}
