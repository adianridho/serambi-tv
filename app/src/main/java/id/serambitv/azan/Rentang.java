package id.serambitv.azan;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Rentang waktu harian pilihan pengurus: tiap ujungnya jam bebas atau beberapa menit dari waktu salat. */
final class Rentang {
    static final int SEMUA_HARI = 127, MAKS_GESER = 180;

    static final class Titik {
        /** null: "menit" adalah menit sejak tengah malam. Selain itu: selisih menit dari waktu salat. */
        final Schedule.Prayer salat;
        final int menit;

        Titik(Schedule.Prayer salat, int menit) {
            this.salat = salat;
            this.menit = salat == null ? Math.max(0, Math.min(1439, menit)) : Math.max(-MAKS_GESER, Math.min(MAKS_GESER, menit));
        }

        /** null bila jadwal salat hari itu belum ada. */
        LocalDateTime pada(Schedule s, LocalDate hari) {
            if (salat == null) return hari.atStartOfDay().plusMinutes(menit);
            LocalTime[] t = s.times(hari);
            return t == null ? null : hari.atTime(t[salat.ordinal()]).plusMinutes(menit);
        }

        static Titik baca(JSONObject o) throws JSONException {
            String nama = o.optString("salat");
            if (nama.isEmpty()) return new Titik(null, o.getInt("menit"));
            for (Schedule.Prayer p : Schedule.Prayer.values()) if (p.name().equals(nama)) return new Titik(p, o.getInt("menit"));
            throw new JSONException("salat tidak dikenal");
        }

        JSONObject json() throws JSONException {
            JSONObject o = new JSONObject().put("menit", menit);
            return salat == null ? o : o.put("salat", salat.name());
        }
    }

    final Titik mulai, selesai;
    /** Bit 0 Senin sampai bit 6 Ahad; hari dihitung dari saat rentang dimulai. */
    final int hari;

    Rentang(Titik mulai, Titik selesai, int hari) {
        this.mulai = mulai;
        this.selesai = selesai;
        this.hari = hari & SEMUA_HARI;
    }

    boolean berlaku(Schedule s, LocalDateTime now) {
        // Kemarin ikut diperiksa: rentang bisa melewati tengah malam.
        for (LocalDate h : new LocalDate[] { now.toLocalDate().minusDays(1), now.toLocalDate() }) {
            if ((hari >> h.getDayOfWeek().getValue() - 1 & 1) == 0) continue;
            LocalDateTime a = mulai.pada(s, h), b = selesai.pada(s, h);
            if (b != null && a != null && !b.isAfter(a)) b = selesai.pada(s, h.plusDays(1));
            if (a != null && b != null && !now.isBefore(a) && now.isBefore(b)) return true;
        }
        return false;
    }

    static Rentang baca(JSONObject o) throws JSONException {
        return new Rentang(Titik.baca(o.getJSONObject("mulai")), Titik.baca(o.getJSONObject("selesai")), o.optInt("hari", SEMUA_HARI));
    }

    JSONObject json() throws JSONException {
        return new JSONObject().put("mulai", mulai.json()).put("selesai", selesai.json()).put("hari", hari);
    }
}
