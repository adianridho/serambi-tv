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

    private final RemoteAuth auth;
    private final byte[] page;
    private final Actions actions;
    private ServerSocket server;
    private ExecutorService pool;

    RemoteServer(RemoteAuth auth, byte[] page, Actions actions) {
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
            socket.setSoTimeout(5000);
            InputStream in = new BufferedInputStream(socket.getInputStream());
            String[] first = line(in).split(" ");
            if (first.length < 2) return;
            String token = null;
            int length = 0;
            for (int i = 0; i < 50; i++) {
                String h = line(in);
                if (h.isEmpty()) break;
                int colon = h.indexOf(':');
                if (colon < 0) continue;
                String name = h.substring(0, colon).trim();
                String value = h.substring(colon + 1).trim();
                if (name.equalsIgnoreCase("X-Token")) token = value;
                if (name.equalsIgnoreCase("Content-Length")) length = Integer.parseInt(value);
            }
            if (length < 0 || length > 2048) return;
            byte[] body = new byte[length];
            for (int off = 0, n; off < length; off += n) {
                n = in.read(body, off, length - off);
                if (n < 0) return;
            }
            respond(socket.getOutputStream(), first[0], first[1], token, new String(body, StandardCharsets.UTF_8));
        } catch (Exception ignored) {
            // Permintaan rusak atau putus: diabaikan.
        }
    }

    private void respond(OutputStream out, String method, String path, String token, String body) throws IOException {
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
