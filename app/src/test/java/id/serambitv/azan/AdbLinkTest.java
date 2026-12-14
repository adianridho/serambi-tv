package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.io.DataInputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import org.junit.Test;

public class AdbLinkTest {
    @Test public void jalankanMengumpulkanKeluaran() throws Exception {
        try (ServerSocket s = new ServerSocket(0)) {
            Thread tv = new Thread(() -> {
                try (Socket c = s.accept()) {
                    DataInputStream in = new DataInputStream(c.getInputStream());
                    OutputStream out = c.getOutputStream();
                    baca(in);
                    kirim(out, "CNXN", 0x01000000, 4096, "device::");
                    baca(in); // OPEN
                    kirim(out, "OKAY", 7, 1, "");
                    kirim(out, "WRTE", 7, 1, "hidup ");
                    baca(in); // OKAY
                    kirim(out, "WRTE", 7, 1, "lagi");
                    baca(in);
                    kirim(out, "CLSE", 7, 1, "");
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            tv.start();
            try (AdbLink l = AdbLink.connect("127.0.0.1", s.getLocalPort(), null, false)) {
                assertEquals("hidup lagi", l.jalankan("echo"));
            }
            tv.join(5000);
        }
    }

    private static void baca(DataInputStream in) throws Exception {
        byte[] h = new byte[24];
        in.readFully(h);
        in.readFully(new byte[ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN).getInt(12)]);
    }

    private static void kirim(OutputStream out, String cmd, int a, int b, String isi) throws Exception {
        byte[] d = isi.getBytes("UTF-8");
        ByteBuffer m = ByteBuffer.allocate(24 + d.length).order(ByteOrder.LITTLE_ENDIAN);
        m.put(cmd.getBytes("US-ASCII")).putInt(a).putInt(b).putInt(d.length).putInt(0).putInt(0).put(d);
        out.write(m.array());
        out.flush();
    }
}
