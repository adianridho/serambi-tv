package id.serambitv.azan;

import android.os.SystemClock;
import android.util.Base64;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

/**
 * Dijalankan lewat app_process sebagai pengguna shell (cara scrcpy), tetap hidup supaya tombol
 * tidak menunggu satu detik lebih untuk memulai `input`. Membaca "k <kode>" atau "t <base64>".
 */
public final class Injector {
    public static void main(String[] args) throws Exception {
        Class<?> type = Class.forName("android.hardware.input.InputManager");
        Object manager = type.getMethod("getInstance").invoke(null);
        Method inject = type.getMethod("injectInputEvent", InputEvent.class, int.class);
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.US_ASCII));
        String line;
        while ((line = in.readLine()) != null) {
            try {
                if (line.startsWith("k ")) {
                    int code = Integer.parseInt(line.substring(2).trim());
                    long now = SystemClock.uptimeMillis();
                    for (int action : new int[]{KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP}) {
                        inject.invoke(manager, new KeyEvent(now, SystemClock.uptimeMillis(), action, code, 0, 0,
                                KeyCharacterMap.VIRTUAL_KEYBOARD, 0, 0, InputDevice.SOURCE_KEYBOARD), 0);
                    }
                } else if (line.startsWith("t ")) {
                    String text = new String(Base64.decode(line.substring(2), Base64.DEFAULT), StandardCharsets.UTF_8);
                    KeyEvent[] events = KeyCharacterMap.load(KeyCharacterMap.VIRTUAL_KEYBOARD)
                            .getEvents(text.toCharArray());
                    if (events != null) {
                        for (KeyEvent e : events) {
                            e.setSource(InputDevice.SOURCE_KEYBOARD);
                            inject.invoke(manager, e, 0);
                        }
                    }
                }
            } catch (Exception e) {
                System.err.println(e);
            }
        }
    }
}
