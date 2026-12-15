package id.serambitv.azan;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.ZoneId;
import java.util.TimeZone;

/** Negara jadwal. Tiap negara memakai sumber resminya sendiri dan menyimpan pilihan wilayahnya sendiri. */
enum Negara {
    ID("Indonesia", "Bimas Islam Kemenag"),
    MY("Malaysia", "JAKIM e-solat"),
    SG("Singapura", "Muis, data.gov.sg"),
    BN("Brunei Darussalam", "KHEU / MORA Brunei");

    static final String[] DISTRIK_BRUNEI = { "Brunei-Muara", "Tutong", "Belait", "Temburong" };

    final String nama, sumber;

    Negara(String nama, String sumber) {
        this.nama = nama;
        this.sumber = sumber;
    }

    /** Pilihan tersimpan; bila belum ada, ditebak dari zona waktu TV. */
    static Negara dari(String simpan, String zonaTv, boolean sudahPunyaKota) {
        for (Negara n : values()) if (n.name().equals(simpan)) return n;
        if (sudahPunyaKota) return ID;
        if ("Asia/Kuala_Lumpur".equals(zonaTv) || "Asia/Kuching".equals(zonaTv)) return MY;
        if ("Asia/Singapore".equals(zonaTv)) return SG;
        if ("Asia/Brunei".equals(zonaTv)) return BN;
        return ID;
    }

    static Negara saved(SharedPreferences p) {
        return dari(p.getString("negara", ""), TimeZone.getDefault().getID(), !p.getString("kabko", "").isEmpty());
    }

    ZoneId zona(String provinsi) {
        switch (this) {
            case MY: return ZoneId.of("Asia/Kuala_Lumpur");
            case SG: return ZoneId.of("Asia/Singapore");
            case BN: return ZoneId.of("Asia/Brunei");
            default: return Kemenag.zone(provinsi);
        }
    }

    static ZoneId zona(Context c) {
        SharedPreferences p = Updater.prefs(c);
        return saved(p).zona(p.getString("prov", ""));
    }

    /** Nama wilayah terpilih, atau kosong bila belum dipilih. */
    static String wilayah(SharedPreferences p) {
        switch (saved(p)) {
            case MY: return p.getString("zona_my", "").isEmpty() ? "" : p.getString("zona_my", "") + " " + p.getString("negeri_my", "");
            case SG: return SG.nama;
            case BN: return p.getString("distrik_bn", "");
            default: return p.getString("kabko", "");
        }
    }

    /** Kunci wilayah: unduhan lama dibuang bila kunci ini berubah. */
    static String tanda(SharedPreferences p) {
        return saved(p) + "|" + wilayah(p) + (saved(p) == ID ? "|" + p.getString("prov", "") : "")
                // Jadwal Muhammadiyah berbeda, jadi jadwal Kemenag lama tidak boleh tercampur.
                + ("MD".equals(Hijri.lembaga(p)) ? "|MD" : "");
    }

    static int selisihBrunei(String distrik) {
        return "Tutong".equals(distrik) ? 1 : "Belait".equals(distrik) ? 3 : 0;
    }
}
