package id.serambitv.azan;

import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import org.junit.Test;

public class PulihkanTest {
    @Test public void perintahDariCatatan() {
        String catatan = "paket com.google.android.tvlauncher\npaket com.miui.tv.analytics\n"
                + "beranda com.google.android.tvlauncher/.MainActivity\n"
                + "atur secure screensaver_components com.google.android.backdrop/.Backdrop\n"
                + "atur system time_12_24 null\n";
        assertEquals(Arrays.asList("pm enable com.google.android.tvlauncher", "pm enable com.miui.tv.analytics",
                "cmd package set-home-activity com.google.android.tvlauncher/.MainActivity",
                "settings put secure screensaver_components com.google.android.backdrop/.Backdrop",
                "settings delete system time_12_24"), Pulihkan.perintah(catatan));
    }

    @Test public void sisipanPerintahDitolak() {
        String jahat = "paket com.a.b; reboot\npaket $(reboot)\nberanda a.b/.C && reboot\n"
                + "atur secure adb_enabled 1\natur global x y\natur system time_12_24 24; reboot\nreboot\n";
        assertEquals(0, Pulihkan.perintah(jahat).size());
    }

    // Satu sambungan untuk semua: dialog izin ADB cukup muncul sekali.
    @Test public void satuSkripUntukSemuaPerintah() {
        assertEquals("pm enable a.b >/dev/null 2>&1 || echo GAGAL; pm enable c.d >/dev/null 2>&1 || echo GAGAL",
                Pulihkan.skrip(Arrays.asList("pm enable a.b", "pm enable c.d")));
        assertEquals(2, Pulihkan.jumlahGagal("GAGAL\nlain\nGAGAL\n"));
        assertEquals(0, Pulihkan.jumlahGagal(""));
    }

    @Test public void kecepatanAnimasiDikembalikan() {
        assertEquals(Arrays.asList("settings put global window_animation_scale 1.0",
                "settings delete global animator_duration_scale"),
                Pulihkan.perintah("atur global window_animation_scale 1.0\natur global animator_duration_scale null\n"));
        assertEquals(0, Pulihkan.perintah("atur global adb_enabled 1\n").size());
    }
}
