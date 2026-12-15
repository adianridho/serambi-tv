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
    static final int[] MENIT_AZAN = { 0, 3, 5, 10 };
    static final int[] MENIT_IQOMAH = { 3, 5, 7, 8, 10, 12, 15, 20 };
    static final int[] MENIT_SALAT = { 5, 10, 15, 20, 30 };
    static final int[] MENIT_JUMAT = { 30, 45, 60, 75 };
    static final int MAKS_FOTO = 30, MAKS_POSTER = 12;
    /** Pilihan menit untuk jarak tayang konten dan redup malam, diisi dari HP. */
    static final String[] ANGKA_HP = { "jedaSebelum", "jedaSesudah", "redupMulai", "redupSelesai" };
    static final int[] BAWAAN_HP = { 0, 0, 60, 30 };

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

    static int angkaHp(Context c, int i) {
        return Updater.prefs(c).getInt(ANGKA_HP[i], BAWAAN_HP[i]);
    }

    static MasjidData baca(Context c) {
        try {
            MasjidData d = MasjidData.baca(new String(Files.readAllBytes(berkas(c).toPath()), StandardCharsets.UTF_8));
            if (d != null) return d;
        } catch (IOException ignored) {
            // belum diisi
        }
        MasjidData baru = new MasjidData();
        baru.mataUang = new String[] { "Rp", "RM", "S$", "B$" }[Negara.saved(Updater.prefs(c)).ordinal()];
        return baru;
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
                    .put("tampilInfak", p.getBoolean("tampil_infak", false)).put("redup", p.getBoolean("redup", false))
                    .put(ANGKA_HP[0], angkaHp(c, 0)).put(ANGKA_HP[1], angkaHp(c, 1))
                    .put(ANGKA_HP[2], angkaHp(c, 2)).put(ANGKA_HP[3], angkaHp(c, 3))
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
            if (o.has("redup")) e.putBoolean("redup", o.optBoolean("redup"));
            for (int i = 0; i < ANGKA_HP.length; i++)
                if (o.has(ANGKA_HP[i])) e.putInt(ANGKA_HP[i], Math.max(0, Math.min(180, o.optInt(ANGKA_HP[i], BAWAAN_HP[i]))));
            e.apply();
        } catch (org.json.JSONException ignored) {
            // sudah diperiksa di atas
        }
        return null;
    }

    @Override public synchronized String unggah(String jenis, byte[] isi) {
        File album = Latar.album(c);
        if (jenis.equals("foto-hapus")) {
            File[] lama = album.listFiles((d, n) -> n.startsWith("hp-"));
            if (lama != null) for (File f : lama) f.delete();
            return null;
        }
        if (jenis.equals("poster-hapus")) {
            String nama = new String(isi, StandardCharsets.UTF_8);
            if (Tayang.namaPoster(nama)) new File(folderPoster(c), nama).delete();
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
        } else {
            album.mkdirs();
            String[] ada = album.list();
            if (ada != null && ada.length >= MAKS_FOTO) return Bahasa.wrap(c).getString(R.string.album_penuh);
            tujuan = new File(album, "hp-" + System.currentTimeMillis() + ".jpg");
        }
        return tulis(tujuan, isi) ? null : Bahasa.wrap(c).getString(R.string.gagal_simpan);
    }

    @Override public String daftarPoster() {
        return new org.json.JSONArray(posters(c)).toString();
    }

    @Override public byte[] poster(String nama) {
        if (!Tayang.namaPoster(nama)) return null;
        try {
            return Files.readAllBytes(new File(folderPoster(c), nama).toPath());
        } catch (IOException e) {
            return null;
        }
    }
}
