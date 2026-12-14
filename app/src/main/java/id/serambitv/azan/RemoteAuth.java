package id.serambitv.azan;

import java.security.SecureRandom;
import java.util.HashSet;
import java.util.Set;
import java.util.function.LongSupplier;

/** PIN untuk remote HP. Lima kali salah, dikunci satu menit. */
final class RemoteAuth {
    private final String pin;
    private final LongSupplier clock;
    private final SecureRandom random = new SecureRandom();
    private final Set<String> tokens = new HashSet<>();
    private int wrong;
    private long lockedUntil;

    RemoteAuth(String pin, LongSupplier clock) {
        this.pin = pin;
        this.clock = clock;
    }

    synchronized boolean locked() {
        return clock.getAsLong() < lockedUntil;
    }

    /** Token bila PIN benar, null bila salah atau sedang dikunci. */
    synchronized String login(String attempt) {
        if (locked()) return null;
        if (!pin.equals(attempt)) {
            if (++wrong >= 5) {
                wrong = 0;
                lockedUntil = clock.getAsLong() + 60_000;
            }
            return null;
        }
        wrong = 0;
        byte[] b = new byte[16];
        random.nextBytes(b);
        StringBuilder s = new StringBuilder();
        for (byte x : b) s.append(String.format("%02x", x & 255));
        tokens.add(s.toString());
        return s.toString();
    }

    synchronized boolean valid(String token) {
        return token != null && tokens.contains(token);
    }
}
