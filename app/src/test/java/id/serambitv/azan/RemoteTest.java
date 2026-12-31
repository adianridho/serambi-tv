package id.serambitv.azan;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.HttpURLConnection;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public class RemoteTest {
    @Test public void pinBenarDapatToken() {
        RemoteAuth a = new RemoteAuth("123456", () -> 0);
        assertNull(a.login("000000"));
        String t = a.login("123456");
        assertNotNull(t);
        assertTrue(a.valid(t));
        assertTrue(!a.valid("x") && !a.valid(null) && !a.valid(""));
    }

    @Test public void limaKaliSalahDikunciSatuMenit() {
        AtomicLong now = new AtomicLong();
        RemoteAuth a = new RemoteAuth("123456", now::get);
        for (int i = 0; i < 5; i++) a.login("000000");
        assertTrue(a.locked());
        assertNull(a.login("123456"));
        now.set(60_001);
        assertNotNull(a.login("123456"));
    }

    @Test public void namaTombol() {
        assertEquals(Integer.valueOf(19), RemoteKeys.code("up"));
        assertEquals(Integer.valueOf(23), RemoteKeys.code("ok"));
        assertNull(RemoteKeys.code("rm -rf"));
    }

    @Test public void teksHanyaYangBisaDiketik() {
        assertEquals("halo 'kata'", RemoteKeys.cleanText("halo \u2018kata\u2019"));
        assertNull(RemoteKeys.cleanText("hai \uD83D\uDE00"));
        assertNull(RemoteKeys.cleanText(""));
    }

    private static String[] call(int port, String method, String path, String body, String token) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL("http://127.0.0.1:" + port + path).openConnection();
        c.setRequestMethod(method);
        if (token != null) c.setRequestProperty("X-Token", token);
        if (body != null) {
            c.setDoOutput(true);
            c.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
        }
        int code = c.getResponseCode();
        InputStream in = code < 400 ? c.getInputStream() : c.getErrorStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int b;
        while (in != null && (b = in.read()) >= 0) out.write(b);
        return new String[]{String.valueOf(code), out.toString("UTF-8")};
    }

    @Test public void serverMenjagaDenganToken() throws Exception {
        List<String> done = new ArrayList<>();
        RemoteServer s = new RemoteServer(new RemoteAuth("123456", System::currentTimeMillis),
                "<html>remote</html>".getBytes(), (kind, value) -> {
            done.add(kind + ":" + value);
            return value.equals("gagal") ? "tidak bisa" : null;
        });
        int port = s.start(0);
        try {
            assertEquals("<html>remote</html>", call(port, "GET", "/", null, null)[1]);
            assertEquals("401", call(port, "POST", "/key", "up", null)[0]);
            assertEquals("403", call(port, "POST", "/login", "999999", null)[0]);
            String token = call(port, "POST", "/login", "123456", null)[1];
            assertEquals("200", call(port, "POST", "/key", "up", token)[0]);
            assertEquals("200", call(port, "POST", "/text", "halo dunia", token)[0]);
            assertEquals("tidak bisa", call(port, "POST", "/app", "gagal", token)[1]);
            assertEquals("404", call(port, "GET", "/lain", null, null)[0]);
            assertEquals(Arrays.asList("key:up", "text:halo dunia", "app:gagal"), done);
        } finally {
            s.stop();
        }
    }

    // adbd tiruan: memeriksa tanda tangan, lalu mencatat perintah dan data.
    private static void send(OutputStream o, String cmd, int a0, int a1, byte[] d) throws Exception {
        ByteBuffer h = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN);
        int c = ByteBuffer.wrap(cmd.getBytes()).order(ByteOrder.LITTLE_ENDIAN).getInt();
        int sum = 0;
        for (byte b : d) sum += b & 255;
        h.putInt(c).putInt(a0).putInt(a1).putInt(d.length).putInt(sum).putInt(~c);
        o.write(h.array());
        o.write(d);
        o.flush();
    }

    private static Object[] recv(DataInputStream in) throws Exception {
        byte[] h = new byte[24];
        in.readFully(h);
        ByteBuffer b = ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN);
        String cmd = new String(h, 0, 4);
        b.getInt();
        int a0 = b.getInt(), a1 = b.getInt();
        byte[] d = new byte[b.getInt()];
        in.readFully(d);
        return new Object[]{cmd, a0, a1, d};
    }

    @Test public void adbMasukDenganTandaTanganLaluMengirim() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        KeyPair k = g.generateKeyPair();
        byte[] token = new byte[20];
        for (int i = 0; i < 20; i++) token[i] = (byte) i;
        List<String> seen = new ArrayList<>();
        try (ServerSocket server = new ServerSocket(0)) {
            Thread t = new Thread(() -> {
                try (Socket c = server.accept()) {
                    DataInputStream in = new DataInputStream(c.getInputStream());
                    OutputStream out = c.getOutputStream();
                    seen.add((String) recv(in)[0]);
                    send(out, "AUTH", 1, 0, token);
                    Object[] sig = recv(in);
                    Signature v = Signature.getInstance("NONEwithRSA");
                    v.initVerify(k.getPublic());
                    v.update(new byte[]{0x30, 0x21, 0x30, 9, 6, 5, 0x2b, 0x0e, 3, 2, 0x1a, 5, 0, 4, 0x14});
                    v.update(token);
                    seen.add("sig " + sig[1] + " " + v.verify((byte[]) sig[3]));
                    send(out, "CNXN", 0x01000000, 4096, "device::\0".getBytes());
                    Object[] open = recv(in);
                    seen.add(open[0] + " " + new String((byte[]) open[3]).replace("\0", ""));
                    int local = (Integer) open[1];
                    send(out, "OKAY", 7, local, new byte[0]);
                    Object[] w = recv(in);
                    seen.add(w[0] + " " + w[2] + " " + new String((byte[]) w[3]).trim());
                    send(out, "OKAY", 7, local, new byte[0]);
                } catch (Exception e) {
                    seen.add(e.toString());
                }
            });
            t.start();
            try (AdbLink link = AdbLink.connect("127.0.0.1", server.getLocalPort(), k, false)) {
                link.open("exec:cat");
                link.write("k 19\n".getBytes());
            }
            t.join(5000);
        }
        assertEquals(Arrays.asList("CNXN", "sig 2 true", "OPEN exec:cat", "WRTE 7 k 19"), seen);
    }

    @Test public void kunciPublikFormatAndroid() throws Exception {
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048);
        RSAPublicKey pub = (RSAPublicKey) g.generateKeyPair().getPublic();
        String s = new String(AdbLink.publicKey(pub), StandardCharsets.US_ASCII);
        assertTrue(s.endsWith(" serambi@tv\0"));
        ByteBuffer b = ByteBuffer.wrap(Base64.getDecoder().decode(s.substring(0, s.indexOf(' ')))).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(524, b.remaining());
        assertEquals(64, b.getInt());
        int n0inv = b.getInt();
        byte[] n = new byte[256];
        b.get(n);
        byte[] be = new byte[256];
        for (int i = 0; i < 256; i++) be[i] = n[255 - i];
        BigInteger modulus = new BigInteger(1, be);
        assertEquals(pub.getModulus(), modulus);
        assertEquals(-1, modulus.intValue() * n0inv);
        byte[] rr = new byte[256];
        b.get(rr);
        for (int i = 0; i < 256; i++) be[i] = rr[255 - i];
        assertArrayEquals(BigInteger.ONE.shiftLeft(4096).mod(modulus).toByteArray(), new BigInteger(1, be).toByteArray());
        assertEquals(65537, b.getInt());
    }

    @Test public void dataMasjidButuhTokenDanBatasUkuran() throws Exception {
        final String[] disimpan = { null };
        RemoteServer.Masjid masjid = new RemoteServer.Masjid() {
            @Override public byte[] halaman() { return "<p>masjid</p>".getBytes(); }
            @Override public String data() { return "{}"; }
            @Override public String simpan(String json) { disimpan[0] = json; return null; }
            @Override public String unggah(String jenis, String nama, byte[] isi) {
                disimpan[0] = jenis + " " + isi.length;
                return null;
            }
            @Override public String video(String nama, long panjang, InputStream isi) throws java.io.IOException {
                long n = 0;
                while (n < panjang && isi.read() >= 0) n++;
                disimpan[0] = "video " + nama + " " + n;
                return null;
            }
            @Override public String konten() { return "[\"p-1.jpg\"]"; }
            @Override public String atur() { return "{}"; }
            @Override public String simpanAtur(String json) { return null; }
            @Override public String daftarKota(String kueri) { return kueri.equals("negara=ID") ? "[]" : null; }
            @Override public String simpanKota(String json) { return null; }
            @Override public String coba(String json) { return null; }
            @Override public byte[] huruf() { return new byte[0]; }
            @Override public byte[] gambar(String nama) { return "p-1.jpg".equals(nama) ? "GAMBAR".getBytes() : null; }
        };
        RemoteServer s = new RemoteServer(new RemoteAuth("123456", System::currentTimeMillis),
                "<p>remote</p>".getBytes(), (k, v) -> null, masjid);
        int port = s.start(0);
        try {
            assertEquals("200 <p>masjid</p>", minta(port, "GET", "/masjid", null, ""));
            assertEquals("401", minta(port, "GET", "/masjid/data", null, "").substring(0, 3));
            assertEquals("401", minta(port, "POST", "/masjid/data", "salah", "{}").substring(0, 3));
            assertNull(disimpan[0]);
            String token = minta(port, "POST", "/login", null, "123456").substring(4);
            assertEquals("200 {}", minta(port, "GET", "/masjid/data", token, ""));
            // Lebih besar dari batas remote (2 KB) tetapi sah untuk data masjid.
            String besar = "{\"teks\":\"" + new String(new char[3000]).replace('\0', 'a') + "\"}";
            assertEquals("200 ok", minta(port, "POST", "/masjid/data", token, besar));
            assertEquals(besar, disimpan[0]);
            // Poster: hanya dengan PIN.
            assertEquals("401", minta(port, "GET", "/masjid/konten", null, "").substring(0, 3));
            assertEquals("401", minta(port, "GET", "/masjid/gambar/p-1.jpg", null, "").substring(0, 3));
            assertEquals("200 [\"p-1.jpg\"]", minta(port, "GET", "/masjid/konten", token, ""));
            assertEquals("200 GAMBAR", minta(port, "GET", "/masjid/gambar/p-1.jpg", token, ""));
            assertEquals("404", minta(port, "GET", "/masjid/gambar/lain.jpg", token, "").substring(0, 3));
            assertEquals("200 ok", minta(port, "POST", "/masjid/poster", token, "abc"));
            assertEquals("poster 3", disimpan[0]);
            assertEquals("200 ok", minta(port, "POST", "/masjid/poster-hapus", token, "p-1.jpg"));
            assertEquals("poster-hapus 7", disimpan[0]);
            // Video lebih besar dari batas gambar dialirkan, dan hanya dengan PIN.
            for (String jalur : new String[] { "/masjid/atur", "/masjid/konten", "/masjid/kota?negara=ID" })
                assertEquals(jalur, "401", minta(port, "GET", jalur, null, "").substring(0, 3));
            for (String jalur : new String[] { "/masjid/atur", "/masjid/kota", "/masjid/coba", "/masjid/video", "/masjid/video-hapus" })
                assertEquals(jalur, "401", minta(port, "POST", jalur, "salah", "x").substring(0, 3));
            String film = new String(new char[RemoteServer.MAKS_GAMBAR + 10]).replace('\0', 'v');
            assertEquals("200 ok", minta(port, "POST", "/masjid/video", token + "\r\nX-Nama: kajian%20subuh.mp4", film));
            assertEquals("video kajian subuh.mp4 " + film.length(), disimpan[0]);
            assertEquals("200 []", minta(port, "GET", "/masjid/kota?negara=ID", token, ""));
            assertEquals("503", minta(port, "GET", "/masjid/kota?negara=X", token, "").substring(0, 3));
        } finally {
            s.stop();
        }
    }

    private static String minta(int port, String cara, String jalur, String token, String isi) throws Exception {
        try (java.net.Socket c = new java.net.Socket("127.0.0.1", port)) {
            byte[] b = isi.getBytes("UTF-8");
            c.getOutputStream().write((cara + " " + jalur + " HTTP/1.1\r\n"
                    + (token == null ? "" : "X-Token: " + token + "\r\n")
                    + "Content-Length: " + b.length + "\r\n\r\n").getBytes("US-ASCII"));
            c.getOutputStream().write(b);
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            byte[] t = new byte[1024];
            for (int n; (n = c.getInputStream().read(t)) > 0; ) o.write(t, 0, n);
            String r = o.toString("UTF-8");
            return r.substring(9, 12) + " " + r.substring(r.indexOf("\r\n\r\n") + 4);
        }
    }
}
