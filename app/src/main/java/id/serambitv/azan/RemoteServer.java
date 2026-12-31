package id.serambitv.azan;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Server HTTP kecil untuk remote di HP. Hanya melayani perangkat di jaringan lokal. */
final class RemoteServer {
    interface Actions {
        /** kind: "key", "text", atau "app". Null bila berhasil, selain itu pesan untuk ditampilkan. */
        String perform(String kind, String value);
    }

    /** Halaman data masjid; semua selain halamannya butuh token. */
    interface Masjid {
        byte[] halaman();
        String data();
        /** Null bila berhasil, selain itu pesan untuk ditampilkan. */
        String simpan(String json);
        /** jenis: "qris", "foto", "foto-hapus", "poster", "poster-hapus", atau "video-hapus" (isi: nama berkas). */
        String unggah(String jenis, String nama, byte[] isi);
        /** Video dialirkan langsung ke berkas, tidak ditampung di memori. */
        String video(String nama, long panjang, InputStream isi) throws IOException;
        /** Daftar gambar dan video beserta sisa ruang, sebagai JSON. */
        String konten();
        /** Gambar kecil poster, video, atau "qris"; null bila tidak ada. */
        byte[] gambar(String nama);
        /** Setelan TV yang bisa diubah dari HP. */
        String atur();
        String simpanAtur(String json);
        /** Daftar provinsi atau kota; kueri mentah seperti "negara=ID&prov=...". Null bila sumbernya tidak terjangkau. */
        String daftarKota(String kueri);
        String simpanKota(String json);
        /** Memperlihatkan redup atau satu konten sebentar di TV. */
        String coba(String json);
        byte[] huruf();
    }

    static final int MAKS_DATA = 128 * 1024, MAKS_GAMBAR = 3 * 1024 * 1024;

    private final Masjid masjid;
    private final RemoteAuth auth;
    private final byte[] page;
    private final Actions actions;
    private ServerSocket server;
    private ExecutorService pool;

    RemoteServer(RemoteAuth auth, byte[] page, Actions actions) {
        this(auth, page, actions, null);
    }

    RemoteServer(RemoteAuth auth, byte[] page, Actions actions, Masjid masjid) {
        this.masjid = masjid;
        this.auth = auth;
        this.page = page;
        this.actions = actions;
    }

    int start(int port) throws IOException {
        server = new ServerSocket(port);
        pool = Executors.newFixedThreadPool(4);
        ServerSocket s = server;
        ExecutorService p = pool;
        new Thread(() -> {
            while (!s.isClosed()) {
                try {
                    Socket c = s.accept();
                    p.execute(() -> serve(c));
                } catch (Exception ignored) {
                    // Socket ditutup saat remote dimatikan.
                }
            }
        }, "serambi-remote").start();
        return s.getLocalPort();
    }

    void stop() {
        try {
            if (server != null) server.close();
        } catch (IOException ignored) { }
        if (pool != null) pool.shutdownNow();
    }

    private void serve(Socket c) {
        try (Socket socket = c) {
            InetAddress from = socket.getInetAddress();
            if (!from.isLoopbackAddress() && !from.isSiteLocalAddress() && !from.isLinkLocalAddress()) return;
            socket.setSoTimeout(10_000);
            InputStream in = new BufferedInputStream(socket.getInputStream());
            String[] first = line(in).split(" ");
            if (first.length < 2) return;
            String token = null, nama = "";
            long panjang = 0;
            for (int i = 0; i < 50; i++) {
                String h = line(in);
                if (h.isEmpty()) break;
                int colon = h.indexOf(':');
                if (colon < 0) continue;
                String name = h.substring(0, colon).trim();
                String value = h.substring(colon + 1).trim();
                if (name.equalsIgnoreCase("X-Token")) token = value;
                if (name.equalsIgnoreCase("Content-Length")) panjang = Long.parseLong(value);
                if (name.equalsIgnoreCase("X-Nama")) nama = value;
            }
            if (masjid != null && first[0].equals("POST") && first[1].equals("/masjid/video") && auth.valid(token)) {
                // Wi-Fi HP bisa tersendat di tengah berkas besar.
                socket.setSoTimeout(30_000);
                balas(socket.getOutputStream(), masjid.video(uraikan(nama), panjang, in));
                return;
            }
            // Badan besar hanya diterima dari yang sudah memasukkan PIN.
            int maks = 2048;
            if (masjid != null && first[1].startsWith("/masjid/") && auth.valid(token))
                maks = first[1].equals("/masjid/data") ? MAKS_DATA : MAKS_GAMBAR;
            int length = (int) Math.max(-1, Math.min(Integer.MAX_VALUE, panjang));
            if (length < 0 || length > maks) {
                // Dibaca sampai habis agar balasan penolakan sempat diterima.
                if (length > 0 && length <= 64 * 1024) for (int sisa = length; sisa > 0 && in.read() >= 0; sisa--) { }
                text(socket.getOutputStream(), auth.valid(token) ? 413 : 401, auth.valid(token) ? "terlalu besar" : "Masukkan PIN");
                return;
            }
            byte[] body = new byte[length];
            for (int off = 0, n; off < length; off += n) {
                n = in.read(body, off, length - off);
                if (n < 0) return;
            }
            respond(socket.getOutputStream(), first[0], first[1], token, uraikan(nama), body);
        } catch (Exception ignored) {
            // Permintaan rusak atau putus: diabaikan.
        }
    }

    private void respond(OutputStream out, String method, String path, String token, String nama, byte[] isi) throws IOException {
        if (masjid != null && path.startsWith("/masjid")) {
            masjid(out, method, path, token, nama, isi);
            return;
        }
        String body = new String(isi, StandardCharsets.UTF_8);
        if (method.equals("GET") && path.equals("/")) {
            write(out, 200, "text/html", page);
        } else if (method.equals("POST") && path.equals("/login")) {
            if (auth.locked()) {
                text(out, 429, "Terlalu banyak salah. Coba lagi 1 menit.");
                return;
            }
            String t = auth.login(body.trim());
            text(out, t == null ? 403 : 200, t == null ? "PIN salah" : t);
        } else if (method.equals("POST") && (path.equals("/key") || path.equals("/text") || path.equals("/app"))) {
            if (!auth.valid(token)) {
                text(out, 401, "Masukkan PIN");
                return;
            }
            String error = actions.perform(path.substring(1), body);
            text(out, error == null ? 200 : 409, error == null ? "ok" : error);
        } else {
            text(out, 404, "tidak ada");
        }
    }

    private void masjid(OutputStream out, String method, String path, String token, String nama, byte[] isi) throws IOException {
        if (method.equals("GET") && path.equals("/masjid")) {
            write(out, 200, "text/html", masjid.halaman());
        } else if (method.equals("GET") && path.equals("/masjid/huruf")) {
            write(out, 200, "font/ttf", masjid.huruf());
        } else if (!auth.valid(token)) {
            text(out, 401, "Masukkan PIN");
        } else if (method.equals("GET") && path.equals("/masjid/data")) {
            write(out, 200, "application/json", masjid.data().getBytes(StandardCharsets.UTF_8));
        } else if (method.equals("POST") && path.equals("/masjid/data")) {
            balas(out, masjid.simpan(new String(isi, StandardCharsets.UTF_8)));
        } else if (method.equals("GET") && path.equals("/masjid/konten")) {
            json(out, masjid.konten());
        } else if (method.equals("GET") && path.startsWith("/masjid/gambar/")) {
            byte[] gambar = masjid.gambar(path.substring("/masjid/gambar/".length()));
            if (gambar == null) text(out, 404, "tidak ada");
            else write(out, 200, "image/jpeg", gambar);
        } else if (method.equals("GET") && path.equals("/masjid/atur")) {
            json(out, masjid.atur());
        } else if (method.equals("POST") && path.equals("/masjid/atur")) {
            balas(out, masjid.simpanAtur(new String(isi, StandardCharsets.UTF_8)));
        } else if (method.equals("GET") && path.startsWith("/masjid/kota?")) {
            String daftar = masjid.daftarKota(path.substring("/masjid/kota?".length()));
            if (daftar == null) text(out, 503, "sumber jadwal tidak terjangkau");
            else json(out, daftar);
        } else if (method.equals("POST") && path.equals("/masjid/kota")) {
            balas(out, masjid.simpanKota(new String(isi, StandardCharsets.UTF_8)));
        } else if (method.equals("POST") && path.equals("/masjid/coba")) {
            balas(out, masjid.coba(new String(isi, StandardCharsets.UTF_8)));
        } else if (method.equals("POST") && path.matches("/masjid/(qris|foto|foto-hapus|poster|poster-hapus|video-hapus)")) {
            balas(out, masjid.unggah(path.substring("/masjid/".length()), nama, isi));
        } else {
            text(out, 404, "tidak ada");
        }
    }

    private static void json(OutputStream out, String isi) throws IOException {
        write(out, 200, "application/json", isi.getBytes(StandardCharsets.UTF_8));
    }

    /** Nama berkas dari HP dikirim dalam bentuk %XX. */
    static String uraikan(String s) {
        try {
            return java.net.URLDecoder.decode(s, "UTF-8");
        } catch (IllegalArgumentException | java.io.UnsupportedEncodingException e) {
            return "";
        }
    }

    private static void balas(OutputStream out, String error) throws IOException {
        text(out, error == null ? 200 : 409, error == null ? "ok" : error);
    }

    private static String line(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        int c;
        while ((c = in.read()) >= 0 && c != '\n') {
            if (b.size() > 4096) throw new IOException("baris terlalu panjang");
            if (c != '\r') b.write(c);
        }
        return new String(b.toByteArray(), StandardCharsets.UTF_8);
    }

    private static void text(OutputStream out, int code, String s) throws IOException {
        write(out, code, "text/plain", s.getBytes(StandardCharsets.UTF_8));
    }

    private static void write(OutputStream out, int code, String type, byte[] body) throws IOException {
        out.write(("HTTP/1.1 " + code + " X\r\nContent-Type: " + type + "; charset=utf-8\r\nContent-Length: "
                + body.length + "\r\nCache-Control: no-store\r\nX-Frame-Options: DENY\r\nConnection: close\r\n\r\n")
                .getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }
}
