package id.serambitv.azan;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** Berkas data masjid di TV, foto QRIS, album pengurus, dan setelan waktunya. */
final class MasjidSimpan implements RemoteServer.Masjid {
    /** Batas bawah dan atas, dalam menit; diatur satu per satu. */
    static final int[] BATAS_AZAN = { 0, 30 }, BATAS_IQOMAH = { 1, 30 }, BATAS_SALAT = { 1, 60 }, BATAS_JUMAT = { 1, 120 };
    static final int MAKS_FOTO = 30, MAKS_POSTER = 30, MAKS_VIDEO = 100;
    static final long MAKS_UKURAN_VIDEO = 300L << 20, SISA_RUANG = 300L << 20;
    /** Jarak tayang konten dari waktu azan, dalam menit, diisi dari HP. */
    static final String[] ANGKA_HP = { "jedaSebelum", "jedaSesudah" };
    static final int[] BAWAAN_HP = { 0, 0 };

    /** Percobaan dari HP: tayang di TV sampai waktunya habis. */
    static volatile long cobaSampai;
    static volatile String cobaKonten;
    static volatile MasjidData.Redup cobaRedup;
    private static final Object UNGGAH = new Object();
    private static final String[] KUNCI_KOTA = { "negara", "prov", "kabko", "zona_my", "negeri_my", "distrik_bn", "hijriah", "hijriah_repo", "jadwal_tanda" };

    private final Context c;

    MasjidSimpan(Context c) {
        this.c = c;
    }

    static File berkas(Context c) {
        return new File(c.getFilesDir(), "masjid.json");
    }

    static File qris(Context c) {
        return new File(c.getFilesDir(), "qris");
    }

    static File folderPoster(Context c) {
        return new File(c.getFilesDir(), "poster");
    }

    static java.util.List<String> posters(Context c) {
        return Tayang.urutPoster(folderPoster(c).list());
    }

    static File folderVideo(Context c) {
        return new File(c.getFilesDir(), "video");
    }

    static java.util.List<String> videos(Context c) {
        return Tayang.urutVideo(folderVideo(c).list());
    }

    static int angkaHp(Context c, int i) {
        return Updater.prefs(c).getInt(ANGKA_HP[i], BAWAAN_HP[i]);
    }

    static MasjidData baca(Context c) {
        try {
            MasjidData d = MasjidData.baca(new String(Files.readAllBytes(berkas(c).toPath()), StandardCharsets.UTF_8));
            if (d != null) {
                pindahkanRedup(c, d);
                return d;
            }
        } catch (IOException ignored) {
            // belum diisi
        }
        MasjidData baru = new MasjidData();
        baru.mataUang = new String[] { "Rp", "RM", "S$", "B$" }[Negara.saved(Updater.prefs(c)).ordinal()];
        pindahkanRedup(c, baru);
        return baru;
    }

    /** Redup malam dari versi lama (Isya sampai Subuh) menjadi satu baris jadwal redup. */
    private static void pindahkanRedup(Context c, MasjidData d) {
        SharedPreferences p = Updater.prefs(c);
        if (d.redupAda || !p.getBoolean("redup", false)) return;
        d.redup.add(new MasjidData.Redup("", true, MasjidData.Gaya.JAM, 30, new Rentang(
                new Rentang.Titik(Schedule.Prayer.ISYA, p.getInt("redupMulai", 60)),
                new Rentang.Titik(Schedule.Prayer.SUBUH, -p.getInt("redupSelesai", 30)), Rentang.SEMUA_HARI)));
    }

    static MasjidJadwal.Atur atur(Context c) {
        SharedPreferences p = Updater.prefs(c);
        // Kunci lama (satu nilai untuk semua) menjadi nilai awal tiap waktu.
        int azan = p.getInt("hitung_azan", 5), iqomah = p.getInt("iqomah", 10), salat = p.getInt("salat_menit", 15);
        int[] a = new int[5], i = new int[5], m = new int[5];
        for (Schedule.Prayer s : Schedule.Prayer.values()) {
            a[s.ordinal()] = p.getInt("hitung_azan_" + s, azan);
            i[s.ordinal()] = p.getInt("iqomah_" + s,
                    s == Schedule.Prayer.MAGHRIB ? p.getInt("iqomah_maghrib", 7) : iqomah);
            m[s.ordinal()] = p.getInt("salat_" + s, salat);
        }
        return new MasjidJadwal.Atur(a, i, m, p.getInt("jumat_menit", 45));
    }

    // Ganti berkas sekaligus, agar TV tidak membaca tulisan setengah jadi.
    private static boolean tulis(File tujuan, byte[] isi) {
        File sementara = new File(tujuan.getPath() + ".baru");
        try (FileOutputStream o = new FileOutputStream(sementara)) {
            o.write(isi);
        } catch (IOException e) {
            return false;
        }
        try {
            Files.move(sementara.toPath(), tujuan.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    @Override public byte[] halaman() {
        try (java.io.InputStream in = c.getAssets().open("masjid.html")) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[4096];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
            String html = new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
            return html.replace("__BAHASA__", Bahasa.kode(c)).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        } catch (IOException e) {
            return new byte[0];
        }
    }

    @Override public String data() {
        try {
            SharedPreferences p = Updater.prefs(c);
            return new org.json.JSONObject(baca(c).json()).put("tampilKas", p.getBoolean("tampil_kas", false))
                    .put("tampilInfak", p.getBoolean("tampil_infak", false))
                    .put(ANGKA_HP[0], angkaHp(c, 0)).put(ANGKA_HP[1], angkaHp(c, 1))
                    .put("bahasa", Bahasa.kode(c)).toString();
        } catch (org.json.JSONException e) {
            return "{}";
        }
    }

    @Override public String simpan(String json) {
        MasjidData d = MasjidData.baca(json);
        if (d == null) return Bahasa.wrap(c).getString(R.string.data_ditolak);
        if (!tulis(berkas(c), d.json().getBytes(StandardCharsets.UTF_8))) return Bahasa.wrap(c).getString(R.string.gagal_simpan);
        try {
            org.json.JSONObject o = new org.json.JSONObject(json);
            SharedPreferences.Editor e = Updater.prefs(c).edit();
            if (o.has("tampilKas")) e.putBoolean("tampil_kas", o.optBoolean("tampilKas"));
            if (o.has("tampilInfak")) e.putBoolean("tampil_infak", o.optBoolean("tampilInfak"));
            for (int i = 0; i < ANGKA_HP.length; i++)
                if (o.has(ANGKA_HP[i])) e.putInt(ANGKA_HP[i], Math.max(0, Math.min(180, o.optInt(ANGKA_HP[i], BAWAAN_HP[i]))));
            e.apply();
        } catch (org.json.JSONException ignored) {
            // sudah diperiksa di atas
        }
        return null;
    }

    @Override public synchronized String unggah(String jenis, String nama, byte[] isi) {
        File album = Latar.album(c);
        if (jenis.equals("foto-hapus")) {
            File[] lama = album.listFiles((d, n) -> n.startsWith("hp-"));
            if (lama != null) for (File f : lama) f.delete();
            return null;
        }
        if (jenis.equals("poster-hapus")) {
            String hapus = new String(isi, StandardCharsets.UTF_8);
            if (Tayang.namaPoster(hapus)) new File(folderPoster(c), hapus).delete();
            namai(hapus, null);
            return null;
        }
        if (jenis.equals("video-hapus")) {
            String hapus = new String(isi, StandardCharsets.UTF_8);
            if (Tayang.namaVideo(hapus)) {
                new File(folderVideo(c), hapus).delete();
                new File(folderVideo(c), hapus + ".jpg").delete();
            }
            namai(hapus, null);
            return null;
        }
        if (!MasjidData.gambar(isi)) return Bahasa.wrap(c).getString(R.string.bukan_gambar);
        File tujuan;
        if (jenis.equals("qris")) tujuan = qris(c);
        else if (jenis.equals("poster")) {
            File dir = folderPoster(c);
            dir.mkdirs();
            if (posters(c).size() >= MAKS_POSTER) return Bahasa.wrap(c).getString(R.string.poster_penuh);
            tujuan = new File(dir, "p-" + System.currentTimeMillis() + ".jpg");
            namai(tujuan.getName(), nama);
        } else {
            album.mkdirs();
            String[] ada = album.list();
            if (ada != null && ada.length >= MAKS_FOTO) return Bahasa.wrap(c).getString(R.string.album_penuh);
            tujuan = new File(album, "hp-" + System.currentTimeMillis() + ".jpg");
        }
        return tulis(tujuan, isi) ? null : Bahasa.wrap(c).getString(R.string.gagal_simpan);
    }

    private File berkasNama() {
        return new File(c.getFilesDir(), "nama-konten.json");
    }

    private org.json.JSONObject namaKonten() {
        try {
            return new org.json.JSONObject(new String(Files.readAllBytes(berkasNama().toPath()), StandardCharsets.UTF_8));
        } catch (IOException | org.json.JSONException e) {
            return new org.json.JSONObject();
        }
    }

    /** Nama asli dari HP, hanya untuk ditampilkan di panel. null: dihapus. */
    private synchronized void namai(String berkas, String nama) {
        try {
            String rapi = nama == null ? "" : nama.replaceAll("\\p{Cntrl}+", " ").trim();
            org.json.JSONObject o = namaKonten();
            if (rapi.isEmpty()) o.remove(berkas);
            else o.put(berkas, rapi.length() <= 80 ? rapi : rapi.substring(0, 80));
            tulis(berkasNama(), o.toString().getBytes(StandardCharsets.UTF_8));
        } catch (org.json.JSONException ignored) {
            // tanpa nama
        }
    }

    @Override public String video(String nama, long panjang, java.io.InputStream isi) throws IOException {
        Context teks = Bahasa.wrap(c);
        // Satu unggahan pada satu waktu; ruang TV terbatas.
        synchronized (UNGGAH) {
            File dir = folderVideo(c);
            dir.mkdirs();
            if (videos(c).size() >= MAKS_VIDEO) return teks.getString(R.string.video_penuh, MAKS_VIDEO);
            if (panjang <= 8 || panjang > MAKS_UKURAN_VIDEO) return teks.getString(R.string.video_besar, MAKS_UKURAN_VIDEO >> 20);
            if (dir.getUsableSpace() - panjang < SISA_RUANG) return teks.getString(R.string.ruang_habis);
            File sementara = new File(dir, "unggahan");
            try {
                try (FileOutputStream o = new FileOutputStream(sementara)) {
                    byte[] b = new byte[64 * 1024];
                    for (long sisa = panjang; sisa > 0; ) {
                        int n = isi.read(b, 0, (int) Math.min(b.length, sisa));
                        if (n < 0) throw new IOException("unggahan terputus");
                        o.write(b, 0, n);
                        sisa -= n;
                    }
                }
                byte[] awal = new byte[8];
                try (java.io.DataInputStream in = new java.io.DataInputStream(new java.io.FileInputStream(sementara))) {
                    in.readFully(awal);
                }
                int detik = MasjidData.video(awal) ? detikVideo(sementara) : 0;
                if (detik <= 0) return teks.getString(R.string.video_ditolak);
                File tujuan = new File(dir, "v-" + System.currentTimeMillis() + "-" + Math.min(99999, detik) + ".mp4");
                if (!sementara.renameTo(tujuan)) return teks.getString(R.string.gagal_simpan);
                namai(tujuan.getName(), nama);
                return null;
            } finally {
                sementara.delete();
            }
        }
    }

    /** Lama video dalam detik, atau 0 bila TV tidak bisa membacanya. */
    private static int detikVideo(File f) {
        android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
        try {
            r.setDataSource(f.getPath());
            if (r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == null) return 0;
            String ms = r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION);
            return ms == null ? 0 : (int) Math.max(1, (Long.parseLong(ms) + 999) / 1000);
        } catch (RuntimeException e) {
            return 0;
        } finally {
            try { r.release(); } catch (Exception ignored) { }
        }
    }

    @Override public String konten() {
        try {
            org.json.JSONObject nama = namaKonten();
            org.json.JSONArray a = new org.json.JSONArray();
            long jumlah = 0;
            for (String p : posters(c)) {
                long n = new File(folderPoster(c), p).length();
                jumlah += n;
                a.put(new org.json.JSONObject().put("id", "poster:" + p).put("nama", nama.optString(p)).put("ukuran", n));
            }
            for (String v : videos(c)) {
                long n = new File(folderVideo(c), v).length();
                jumlah += n;
                a.put(new org.json.JSONObject().put("id", "video:" + v).put("nama", nama.optString(v)).put("ukuran", n)
                        .put("detik", Tayang.detikVideo(v)));
            }
            long ruang = Math.max(0, c.getFilesDir().getUsableSpace() - SISA_RUANG);
            return new org.json.JSONObject().put("isi", a).put("terpakai", jumlah).put("ruang", ruang).put("qris", qris(c).isFile())
                    .put("maksVideo", MAKS_UKURAN_VIDEO).put("maksPoster", MAKS_POSTER).put("maksJumlahVideo", MAKS_VIDEO).toString();
        } catch (org.json.JSONException e) {
            return "{}";
        }
    }

    @Override public byte[] gambar(String nama) {
        File f = nama.equals("qris") ? qris(c) : Tayang.namaPoster(nama) ? new File(folderPoster(c), nama)
                : Tayang.namaVideo(nama) ? sampul(nama) : null;
        if (f == null) return null;
        try {
            return Files.readAllBytes(f.toPath());
        } catch (IOException e) {
            return null;
        }
    }

    // Gambar sampul video dibuat sekali lalu disimpan di sebelahnya.
    private synchronized File sampul(String nama) {
        File video = new File(folderVideo(c), nama), f = new File(folderVideo(c), nama + ".jpg");
        if (f.isFile() || !video.isFile()) return f;
        android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
        try {
            r.setDataSource(video.getPath());
            android.graphics.Bitmap b = r.getFrameAtTime(1_000_000);
            if (b == null) return f;
            int lebar = 320, tinggi = Math.max(1, b.getHeight() * lebar / Math.max(1, b.getWidth()));
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            android.graphics.Bitmap.createScaledBitmap(b, lebar, tinggi, true).compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, o);
            tulis(f, o.toByteArray());
        } catch (RuntimeException ignored) {
            // tanpa sampul
        } finally {
            try { r.release(); } catch (Exception ignored) { }
        }
        return f;
    }

    // Berkas huruf dibaca mentah untuk panel HP.
    @android.annotation.SuppressLint("ResourceType")
    @Override public byte[] huruf() {
        try (java.io.InputStream in = c.getResources().openRawResource(R.font.outfit)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[8192];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
            return out.toByteArray();
        } catch (IOException e) {
            return new byte[0];
        }
    }

    @Override public String atur() {
        try {
            SharedPreferences p = Updater.prefs(c);
            Context teks = Bahasa.wrap(c);
            Negara negara = Negara.saved(p);
            java.time.LocalDateTime now = java.time.LocalDateTime.now(Negara.zona(c));
            MasjidJadwal.Atur a = atur(c);
            File akar = MainActivity.soundRoot(c);
            Schedule s = Schedule.parse(Updater.read(c));
            java.time.LocalTime[] t = s.times(now.toLocalDate()), x = s.extras(now.toLocalDate());
            org.json.JSONArray waktu = new org.json.JSONArray(), jam = new org.json.JSONArray(), lain = new org.json.JSONArray();
            for (Schedule.Prayer q : Schedule.Prayer.values()) {
                String simpan = p.getString("suara_" + q, "");
                File f = Sounds.choose(akar, q, simpan);
                waktu.put(new org.json.JSONObject().put("azan", a.azan(q)).put("iqomah", a.iqomah(q)).put("salat", a.salat(q))
                        .put("suara", Sounds.OFF.equals(simpan) ? Sounds.OFF : f == null ? Sounds.BUILT_IN : f.getName()));
                if (t != null) jam.put(t[q.ordinal()].toString());
            }
            if (x != null) for (java.time.LocalTime y : x) lain.put(y.toString());
            org.json.JSONArray latar = new org.json.JSONArray();
            for (String id : Latar.pilihan(Mode.MASJID))
                if (!"api air akuarium".contains(id)) latar.put(new org.json.JSONObject().put("id", id).put("nama", Latar.label(teks, id)));
            org.json.JSONArray kota = new org.json.JSONArray();
            for (Negara n : Negara.values()) kota.put(new org.json.JSONObject().put("id", n.name()).put("nama", n.nama));
            return new org.json.JSONObject().put("negara", negara.name()).put("daftarNegara", kota).put("kota", Negara.wilayah(p))
                    .put("prov", negara == Negara.ID ? p.getString("prov", "") : "").put("sumber", negara.sumber)
                    .put("sekarang", now.withNano(0).toString()).put("jam", jam).put("lain", lain)
                    .put("hijriah", Hijri.label(now.toLocalDate(), Hijri.saved(c), teks.getResources().getStringArray(R.array.bulan_hijriah)))
                    .put("waktu", waktu).put("jumat", a.jumat).put("volume", Volume.saved(c))
                    .put("suaraSubuh", new org.json.JSONArray(Sounds.list(Sounds.dir(akar, Schedule.Prayer.SUBUH))))
                    .put("suaraLain", new org.json.JSONArray(Sounds.list(akar)))
                    .put("kolom", p.getBoolean("kolom", false)).put("terang", p.getBoolean("terang", false))
                    .put("latar", Latar.saved(c)).put("daftarLatar", latar).put("gantiFoto", Latar.detik(c))
                    .put("tampil", MasjidActivity.tampak).put("versi", Pasang.versi(c)).toString();
        } catch (org.json.JSONException e) {
            return "{}";
        }
    }

    private static int batas(int n, int[] b) {
        return Math.max(b[0], Math.min(b[1], n));
    }

    /** Hanya kunci yang dikirim yang diubah. */
    @Override public String simpanAtur(String json) {
        try {
            org.json.JSONObject o = new org.json.JSONObject(json);
            SharedPreferences.Editor e = Updater.prefs(c).edit();
            org.json.JSONArray w = o.optJSONArray("waktu");
            if (w != null) for (Schedule.Prayer q : Schedule.Prayer.values()) {
                org.json.JSONObject x = w.optJSONObject(q.ordinal());
                if (x == null) continue;
                if (x.has("azan")) e.putInt("hitung_azan_" + q, batas(x.getInt("azan"), BATAS_AZAN));
                if (x.has("iqomah")) e.putInt("iqomah_" + q, batas(x.getInt("iqomah"), BATAS_IQOMAH));
                if (x.has("salat")) e.putInt("salat_" + q, batas(x.getInt("salat"), BATAS_SALAT));
                String suara = x.optString("suara");
                if (suara.equals(Sounds.OFF) || suara.equals(Sounds.BUILT_IN)
                        || Sounds.list(Sounds.dir(MainActivity.soundRoot(c), q)).contains(suara)) e.putString("suara_" + q, suara);
            }
            if (o.has("jumat")) e.putInt("jumat_menit", batas(o.getInt("jumat"), BATAS_JUMAT));
            if (o.has("volume")) {
                int v = o.getInt("volume");
                e.putInt("volume", v <= 0 ? Volume.FOLLOW_TV : Math.min(100, v));
            }
            if (o.has("kolom")) e.putBoolean("kolom", o.getBoolean("kolom"));
            if (o.has("terang")) e.putBoolean("terang", o.getBoolean("terang"));
            if (Latar.pilihan(Mode.MASJID).contains(o.optString("latar"))) e.putString("latar", o.optString("latar"));
            if (o.has("gantiFoto")) e.putInt("ganti_foto", batas(o.getInt("gantiFoto"), new int[] { Latar.DETIK_MIN, Latar.DETIK_MAKS }));
            // Layar masjid menggambar ulang bila angka ini berubah.
            e.putLong("panel_ubah", System.currentTimeMillis()).apply();
            return null;
        } catch (org.json.JSONException e) {
            return Bahasa.wrap(c).getString(R.string.data_ditolak);
        }
    }

    private static String nilai(String kueri, String kunci) {
        for (String k : kueri.split("&")) if (k.startsWith(kunci + "=")) return RemoteServer.uraikan(k.substring(kunci.length() + 1));
        return "";
    }

    private static org.json.JSONObject butir(String id, String nama) throws org.json.JSONException {
        return new org.json.JSONObject().put("id", id).put("nama", nama);
    }

    @Override public String daftarKota(String kueri) {
        String negara = nilai(kueri, "negara"), prov = nilai(kueri, "prov");
        org.json.JSONArray out = new org.json.JSONArray();
        try {
            if (negara.equals("BN")) for (String d : Negara.DISTRIK_BRUNEI) out.put(butir(d, d));
            else if (negara.equals("SG")) out.put(butir("SG", Negara.SG.nama));
            else if (negara.equals("MY")) {
                java.util.Set<String> negeri = new java.util.LinkedHashSet<>();
                try (java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(
                        c.getAssets().open("zon_my.txt"), StandardCharsets.UTF_8))) {
                    for (String s; (s = r.readLine()) != null; ) {
                        String[] z = s.split("\\|");
                        if (z.length != 3) continue;
                        if (prov.isEmpty()) negeri.add(z[1]);
                        else if (z[1].equals(prov)) out.put(butir(z[0], z[0] + "  " + z[2]));
                    }
                }
                for (String n : negeri) out.put(butir(n, n));
            } else {
                java.util.List<Kemenag.Item> l = Kemenag.provinces();
                if (!prov.isEmpty()) l = Kemenag.cities(Kemenag.find(l, prov).id);
                for (Kemenag.Item i : l) out.put(butir(i.name, i.name));
            }
            return out.toString();
        } catch (IOException | org.json.JSONException e) {
            return null;
        }
    }

    @Override public String simpanKota(String json) {
        Context teks = Bahasa.wrap(c);
        try {
            org.json.JSONObject o = new org.json.JSONObject(json);
            Negara n = Negara.valueOf(o.getString("negara"));
            String prov = o.optString("prov"), kota = o.optString("kota");
            if (kota.isEmpty() && n != Negara.SG || prov.length() > 80 || kota.length() > 80 || (prov + kota).matches(".*\\p{Cntrl}.*"))
                return teks.getString(R.string.data_ditolak);
            SharedPreferences p = Updater.prefs(c);
            // Dicatat dulu: bila unduhan gagal, kota dan jadwal lama dipulihkan agar azan tidak ikut mati.
            String jadwalLama = Updater.read(c);
            java.util.Map<String, Object> lama = new java.util.HashMap<>();
            for (String k : KUNCI_KOTA) lama.put(k, p.getAll().get(k));
            SharedPreferences.Editor e = p.edit().putString("negara", n.name());
            if (n != Negara.saved(p)) e.remove("hijriah").remove("hijriah_repo");
            if (n == Negara.ID) e.putString("prov", prov).putString("kabko", kota);
            else if (n == Negara.MY) e.putString("zona_my", kota).putString("negeri_my", prov);
            else if (n == Negara.BN) e.putString("distrik_bn", kota);
            e.commit();
            // Jadwal kota lama tidak boleh dipakai di kota baru.
            Updater.file(c).delete();
            if (Updater.update(c)) return null;
            SharedPreferences.Editor pulih = p.edit();
            for (String k : KUNCI_KOTA) {
                Object v = lama.get(k);
                if (v instanceof Integer) pulih.putInt(k, (Integer) v);
                else if (v instanceof String) pulih.putString(k, (String) v);
                else pulih.remove(k);
            }
            pulih.commit();
            if (!jadwalLama.isEmpty()) tulis(Updater.file(c), jadwalLama.getBytes(StandardCharsets.UTF_8));
            return teks.getString(R.string.gagal_unduh);
        } catch (org.json.JSONException | IllegalArgumentException e) {
            return teks.getString(R.string.data_ditolak);
        }
    }

    @Override public String coba(String json) {
        if (!MasjidActivity.tampak) return Bahasa.wrap(c).getString(R.string.buka_layar_dulu);
        try {
            org.json.JSONObject o = new org.json.JSONObject(json);
            MasjidData.Redup r = null;
            String konten = o.optString("konten");
            if (o.has("gaya")) r = new MasjidData.Redup("", true, MasjidData.Gaya.valueOf(o.getString("gaya")), o.optInt("terang", 30), null);
            else if (!Tayang.namaIsi(konten)) return Bahasa.wrap(c).getString(R.string.data_ditolak);
            cobaRedup = r;
            cobaKonten = r == null ? konten : null;
            cobaSampai = System.currentTimeMillis() + (r == null ? 20_000 : 8_000);
            return null;
        } catch (org.json.JSONException | IllegalArgumentException e) {
            return Bahasa.wrap(c).getString(R.string.data_ditolak);
        }
    }
}
