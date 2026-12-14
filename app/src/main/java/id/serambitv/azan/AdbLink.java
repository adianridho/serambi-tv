package id.serambitv.azan;

import java.io.Closeable;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;

/** Klien ADB seperlunya: masuk dengan kunci sendiri, buka satu aliran, kirim data. */
final class AdbLink implements Closeable {
    /** TV belum mengizinkan kunci aplikasi ini. */
    static final class NotAuthorized extends IOException {
        NotAuthorized() {
            super("belum diizinkan");
        }
    }

    private static final int CNXN = id("CNXN"), AUTH = id("AUTH"), OPEN = id("OPEN"),
            OKAY = id("OKAY"), WRTE = id("WRTE"), CLSE = id("CLSE");

    private static final class Message {
        int command, arg0, arg1;
        byte[] data;
    }

    private final Socket socket;
    private final DataInputStream in;
    private final OutputStream out;
    private int remote;

    private AdbLink(Socket socket) throws IOException {
        this.socket = socket;
        in = new DataInputStream(socket.getInputStream());
        out = socket.getOutputStream();
    }

    /** offerKey: tawarkan kunci ke TV, yang memunculkan dialog izin debugging di layar. */
    static AdbLink connect(String host, int port, KeyPair key, boolean offerKey)
            throws IOException, GeneralSecurityException {
        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(host, port), 3000);
            s.setSoTimeout(5000);
            AdbLink link = new AdbLink(s);
            link.send(CNXN, 0x01000000, 4096, "host::\0".getBytes(StandardCharsets.US_ASCII));
            Message m = link.read();
            if (m.command == AUTH) {
                link.send(AUTH, 2, 0, sign(key, m.data));
                m = link.read();
            }
            if (m.command == AUTH) {
                if (!offerKey) throw new NotAuthorized();
                // Menunggu orang menekan "Izinkan" di TV.
                s.setSoTimeout(60_000);
                link.send(AUTH, 3, 0, publicKey((RSAPublicKey) key.getPublic()));
                try {
                    m = link.read();
                } catch (SocketTimeoutException e) {
                    throw new NotAuthorized();
                }
                s.setSoTimeout(5000);
            }
            if (m.command != CNXN) throw new IOException("jawaban ADB tidak dikenal");
            return link;
        } catch (IOException | GeneralSecurityException e) {
            s.close();
            throw e;
        }
    }

    /** Buka layanan, misalnya "exec:perintah". */
    void open(String service) throws IOException {
        send(OPEN, 1, 0, (service + "\0").getBytes(StandardCharsets.UTF_8));
        Message m = read();
        if (m.command != OKAY) throw new IOException("layanan ADB ditolak");
        remote = m.arg0;
    }

    /** Jalankan satu perintah shell dan kembalikan keluarannya. */
    String jalankan(String perintah) throws IOException {
        open("exec:" + perintah);
        java.io.ByteArrayOutputStream hasil = new java.io.ByteArrayOutputStream();
        while (true) {
            Message m = read();
            if (m.command == CLSE) break;
            if (m.command != WRTE) continue;
            if (hasil.size() < 1 << 16) hasil.write(m.data);
            send(OKAY, 1, remote, new byte[0]);
        }
        return new String(hasil.toByteArray(), StandardCharsets.UTF_8);
    }

    /** Kirim ke aliran yang terbuka dan tunggu diterima. */
    void write(byte[] data) throws IOException {
        send(WRTE, 1, remote, data);
        while (true) {
            Message m = read();
            if (m.command == OKAY) return;
            if (m.command == CLSE) throw new IOException("aliran ADB tertutup");
            if (m.command == WRTE) send(OKAY, 1, remote, new byte[0]);
        }
    }

    @Override public void close() throws IOException {
        socket.close();
    }

    private static int id(String s) {
        return ByteBuffer.wrap(s.getBytes(StandardCharsets.US_ASCII)).order(ByteOrder.LITTLE_ENDIAN).getInt();
    }

    private void send(int command, int arg0, int arg1, byte[] data) throws IOException {
        int sum = 0;
        for (byte b : data) sum += b & 255;
        ByteBuffer m = ByteBuffer.allocate(24 + data.length).order(ByteOrder.LITTLE_ENDIAN);
        m.putInt(command).putInt(arg0).putInt(arg1).putInt(data.length).putInt(sum).putInt(~command).put(data);
        out.write(m.array());
        out.flush();
    }

    private Message read() throws IOException {
        byte[] head = new byte[24];
        in.readFully(head);
        ByteBuffer h = ByteBuffer.wrap(head).order(ByteOrder.LITTLE_ENDIAN);
        Message m = new Message();
        m.command = h.getInt();
        m.arg0 = h.getInt();
        m.arg1 = h.getInt();
        int length = h.getInt();
        if (length < 0 || length > 1 << 20) throw new IOException("pesan ADB rusak");
        m.data = new byte[length];
        in.readFully(m.data);
        return m;
    }

    // adbd memeriksa token 20 byte seolah-olah itu hasil SHA-1.
    private static byte[] sign(KeyPair key, byte[] token) throws GeneralSecurityException {
        Signature s = Signature.getInstance("NONEwithRSA");
        s.initSign(key.getPrivate());
        s.update(new byte[]{0x30, 0x21, 0x30, 9, 6, 5, 0x2b, 0x0e, 3, 2, 0x1a, 5, 0, 4, 0x14});
        s.update(token);
        return s.sign();
    }

    /** Kunci publik dalam format Android (struct mincrypt, base64). */
    static byte[] publicKey(RSAPublicKey key) {
        BigInteger n = key.getModulus();
        BigInteger two32 = BigInteger.ONE.shiftLeft(32);
        ByteBuffer b = ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(64);
        b.putInt(two32.subtract(n.modInverse(two32)).intValue());
        little(b, n);
        little(b, BigInteger.ONE.shiftLeft(4096).mod(n));
        b.putInt(key.getPublicExponent().intValue());
        return (Base64.getEncoder().encodeToString(b.array()) + " serambi@tv\0").getBytes(StandardCharsets.US_ASCII);
    }

    private static void little(ByteBuffer b, BigInteger v) {
        for (int i = 0; i < 256; i++) b.put(v.shiftRight(8 * i).byteValue());
    }
}
