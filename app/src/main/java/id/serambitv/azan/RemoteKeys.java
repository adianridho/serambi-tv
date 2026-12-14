package id.serambitv.azan;

import java.util.HashMap;
import java.util.Map;

/** Nama tombol di halaman remote → keycode Android. Hanya yang terdaftar yang diterima. */
final class RemoteKeys {
    private static final Map<String, Integer> CODES = new HashMap<>();

    static {
        Object[] t = {"up", 19, "down", 20, "left", 21, "right", 22, "ok", 23, "back", 4, "home", 3,
                "menu", 82, "settings", 176, "volup", 24, "voldown", 25, "mute", 164, "play", 85,
                "rew", 89, "ff", 90, "power", 26, "enter", 66, "del", 67};
        for (int i = 0; i < t.length; i += 2) CODES.put((String) t[i], (Integer) t[i + 1]);
    }

    static Integer code(String name) {
        return CODES.get(name);
    }
}
