package id.serambitv.azan;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BerandaGantiTest {
    private static final String GTV = "com.google.android.apps.tv.launcherx";

    @Test public void berandaBawaanDiambilAlih() {
        assertTrue(BerandaGanti.ambilAlih(true, GTV, GTV + ".home.HomeActivity"));
        assertTrue(BerandaGanti.ambilAlih(true, "com.google.android.tvlauncher", "com.google.android.tvlauncher.MainActivity"));
    }

    @Test public void dimatikanDiPengaturan() { assertFalse(BerandaGanti.ambilAlih(false, GTV, GTV + ".home.HomeActivity")); }

    // Layar lain milik beranda bawaan (profil, dialog) dan aplikasi lain tidak diganggu.
    @Test public void selainBerandaDibiarkan() {
        assertFalse(BerandaGanti.ambilAlih(true, GTV, GTV + ".profile.ProfileActivity"));
        assertFalse(BerandaGanti.ambilAlih(true, "com.netflix.ninja", "com.netflix.ninja.MainActivity"));
        assertFalse(BerandaGanti.ambilAlih(true, null, null));
    }

    // Home yang ditekan saat beranda bawaan sudah di depan tidak memicu peristiwa jendela,
    // jadi sinyal tombol Home dari sistem juga dipakai.
    @Test public void tombolHomeMembukaBeranda() {
        assertTrue(BerandaGanti.tombolHome(true, "homekey"));
        assertFalse(BerandaGanti.tombolHome(false, "homekey"));
        assertFalse(BerandaGanti.tombolHome(true, "recentapps"));
        assertFalse(BerandaGanti.tombolHome(true, null));
    }
}
