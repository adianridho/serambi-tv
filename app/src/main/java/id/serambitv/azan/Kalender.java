package id.serambitv.azan;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Kalender Hijriah satu lembaga: tanggal 1 tiap bulan. Negara dan ormas bisa berbeda sehari,
 * jadi masing-masing punya tabelnya sendiri. Di luar tabel dipakai Umm al-Qura.
 */
final class Kalender {
    static final String[] SEMUA = { "ID", "NU", "MD", "MY", "SG", "BN" };

    final int koreksi;
    private final Map<Integer, LocalDate> awal;
    private final TreeMap<LocalDate, Integer> urut = new TreeMap<>();

    private Kalender(Map<Integer, LocalDate> awal, int koreksi) {
        this.awal = awal;
        this.koreksi = koreksi;
        for (Map.Entry<Integer, LocalDate> e : awal.entrySet()) urut.put(e.getValue(), e.getKey());
    }

    static int kunci(int tahun, int bulan) {
        return tahun * 12 + bulan - 1;
    }

    /** Kalender yang dipakai: di Indonesia menurut pilihan lembaga, di negara lain resmi negaranya. */
    static String id(Negara negara, String lembaga) {
        if (negara != Negara.ID) return negara.name();
        return "NU".equals(lembaga) || "MD".equals(lembaga) ? lembaga : "ID";
    }

    static Kalender dasar(String id) {
        Map<Integer, LocalDate> m = new HashMap<>();
        if ("MD".equals(id)) {
            // Kalender Hijriah Global Tunggal (khgt.muhammadiyah.or.id), 1448 dan 1449.
            isi(m, 1448, 1, "2026-06-16", "2026-07-15", "2026-08-14", "2026-09-12", "2026-10-12", "2026-11-10",
                    "2026-12-10", "2027-01-09", "2027-02-08", "2027-03-09", "2027-04-08", "2027-05-07");
            isi(m, 1449, 1, "2027-06-06", "2027-07-05", "2027-08-03", "2027-09-02", "2027-10-01", "2027-10-31",
                    "2027-11-29", "2027-12-29", "2028-01-28", "2028-02-26", "2028-03-27", "2028-04-26");
        } else if ("ID".equals(id) || "NU".equals(id)) {
            // Kalender Hijriah Indonesia terbitan Kemenag.
            isi(m, 1448, 6, "2026-11-11", "2026-12-10", "2027-01-09", "2027-02-08", "2027-03-10", "2027-04-08",
                    "2027-05-08");
            isi(m, 1449, 1, "2027-06-06", "2027-07-06", "2027-08-04", "2027-09-02", "2027-10-02", "2027-10-31",
                    "2027-11-30", "2027-12-29");
            // Ikhbar Lembaga Falakiyah PBNU (istikmal).
            if ("NU".equals(id)) isi(m, 1448, 7, "2026-12-11");
        } else {
            // Takwim MUIS 2026-2027; Malaysia dan Brunei juga memakai ini sebelum datanya terunduh.
            isi(m, 1447, 8, "2026-01-20", "2026-02-19", "2026-03-21", "2026-04-19", "2026-05-18");
            isi(m, 1448, 1, "2026-06-17", "2026-07-16", "2026-08-14", "2026-09-13", "2026-10-12", "2026-11-11",
                    "2026-12-11", "2027-01-10", "2027-02-08", "2027-03-10", "2027-04-09", "2027-05-08");
            isi(m, 1449, 1, "2027-06-06", "2027-07-06", "2027-08-04", "2027-09-02", "2027-10-02", "2027-10-31",
                    "2027-11-30", "2027-12-30");
        }
        return new Kalender(m, 0);
    }

    private static void isi(Map<Integer, LocalDate> m, int tahun, int bulan, String... tanggal) {
        for (int i = 0; i < tanggal.length; i++) m.put(kunci(tahun, bulan) + i, LocalDate.parse(tanggal[i]));
    }

    /** Tanggal awal bulan yang lebih baru (unduhan atau pengumuman) menimpa tabel. */
    Kalender tambah(Map<Integer, LocalDate> lapisan) {
        Map<Integer, LocalDate> m = new HashMap<>(awal);
        m.putAll(lapisan);
        return new Kalender(m, koreksi);
    }

    Kalender geser(int hari) {
        return new Kalender(awal, hari);
    }

    /** Perkiraan tanggal 1 suatu bulan, untuk menolak pengumuman yang salah ketik. */
    LocalDate perkiraan(int kunci) {
        LocalDate ada = awal.get(kunci);
        if (ada != null) return ada;
        return LocalDate.from(HijrahDate.of(kunci / 12, kunci % 12 + 1, 1));
    }

    /** { tahun, bulan 1-12, tanggal } Hijriah, sudah termasuk koreksi. */
    int[] of(LocalDate hari) {
        LocalDate day = hari.plusDays(koreksi);
        Map.Entry<LocalDate, Integer> e = urut.floorEntry(day);
        if (e != null) {
            long n = ChronoUnit.DAYS.between(e.getKey(), day);
            // Pengumuman yang menunda awal bulan berikutnya tidak boleh melempar ke Umm al-Qura.
            if (n == 30 && urut.higherKey(day) != null) n = 29;
            if (n < 30) return new int[] { e.getValue() / 12, e.getValue() % 12 + 1, (int) n + 1 };
        }
        HijrahDate h = HijrahDate.from(day);
        return new int[] { h.get(ChronoField.YEAR), h.get(ChronoField.MONTH_OF_YEAR), h.get(ChronoField.DAY_OF_MONTH) };
    }

    private static final Pattern TARIKH = Pattern.compile("^\\s*(\\d{1,2})\\s+([A-Za-z' ]+?)\\s*(1[45]\\d\\d)");
    private static final String[] EJAAN = { "muh.*", "safar", "rab.*aw.*", "rabiulak.*", "j[au]madilaw.*", "j[au]madilak.*",
            "r[ea]jab", "sya[abk].*", "rama.*", "syaw.*", "zulk.*", "zulh.*" };

    /** "5 Rejab 1448 H" menjadi { 1448, 7, 5 }, atau null bila tidak dikenali. */
    static int[] baca(String tarikh) {
        Matcher m = TARIKH.matcher(tarikh);
        if (!m.find()) return null;
        String nama = m.group(2).toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        for (int i = 0; i < EJAAN.length; i++)
            if (nama.matches(EJAAN[i])) return new int[] { Integer.parseInt(m.group(3)), i + 1, Integer.parseInt(m.group(1)) };
        return null;
    }

    /** Awal bulan dari tanggal harian; suara terbanyak, supaya satu salah ketik tidak menggeser bulan. */
    static Map<Integer, LocalDate> dariHarian(Map<LocalDate, int[]> hari) {
        Map<Integer, Map<LocalDate, Integer>> suara = new HashMap<>();
        for (Map.Entry<LocalDate, int[]> e : hari.entrySet()) {
            int[] h = e.getValue();
            if (h == null || h[1] < 1 || h[1] > 12 || h[2] < 1 || h[2] > 30) continue;
            suara.computeIfAbsent(kunci(h[0], h[1]), k -> new HashMap<>())
                    .merge(e.getKey().minusDays(h[2] - 1), 1, Integer::sum);
        }
        Map<Integer, LocalDate> hasil = new HashMap<>();
        for (Map.Entry<Integer, Map<LocalDate, Integer>> e : suara.entrySet()) {
            Map.Entry<LocalDate, Integer> menang = null;
            for (Map.Entry<LocalDate, Integer> c : e.getValue().entrySet())
                if (menang == null || c.getValue() > menang.getValue()) menang = c;
            hasil.put(e.getKey(), menang.getKey());
        }
        return hasil;
    }

    /** "1448-07=2026-12-11;..." untuk disimpan. */
    static String keTeks(Map<Integer, LocalDate> m) {
        StringBuilder s = new StringBuilder();
        for (Map.Entry<Integer, LocalDate> e : new TreeMap<>(m).entrySet())
            s.append(String.format(Locale.ROOT, "%d-%02d=%s;", e.getKey() / 12, e.getKey() % 12 + 1, e.getValue()));
        return s.toString();
    }

    static Map<Integer, LocalDate> dariTeks(String teks) {
        Map<Integer, LocalDate> m = new HashMap<>();
        for (String bagian : teks.split(";")) {
            String[] f = bagian.split("=");
            if (f.length != 2) continue;
            Integer k = bacaKunci(f[0]);
            try {
                if (k != null) m.put(k, LocalDate.parse(f[1]));
            } catch (DateTimeException rusak) {
                // dilewati
            }
        }
        return m;
    }

    /** "1448-07" menjadi kunci bulan, atau null. */
    static Integer bacaKunci(String s) {
        if (!s.matches("1[45]\\d\\d-(0[1-9]|1[0-2])")) return null;
        return kunci(Integer.parseInt(s.substring(0, 4)), Integer.parseInt(s.substring(5)));
    }
}
