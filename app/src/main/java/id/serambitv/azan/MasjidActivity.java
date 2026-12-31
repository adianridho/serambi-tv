package id.serambitv.azan;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.File;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Layar TV masjid. Digambar pada kanvas 1280x720 seperti rancangannya, lalu diskalakan ke layar. */
public class MasjidActivity extends Activity {
    // Warna tiap waktu pada tema terang, urut Subuh sampai Isya.
    private static final int[] WARNA = { Color.rgb(45, 108, 170), Color.rgb(188, 112, 22), Color.rgb(124, 78, 156),
            Color.rgb(184, 74, 46), Color.rgb(52, 60, 128) };
    private static final String[] ARAB = { "الفجر", "الظهر", "العصر", "المغرب", "العشاء" };

    /** Terlihat di layar; pengingat kecil tidak perlu selama ini. */
    static boolean tampak;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout panggung;
    private float k;
    private Context teks;
    private MasjidData data;
    private List<MasjidData.Kutipan> bawaan = new ArrayList<>();
    private Schedule jadwal;
    private Slide slide;
    private ImageView latar;
    private String kunci = "";
    private long dibaca = -1;
    // Warna mengikuti tema; diisi ulang tiap layar digambar.
    private int dasar, isi_, aksen, teksW, diAksen, teduhW, chip, redupTeks;
    private boolean terang, kolom;
    // Teks yang berubah tiap detik.
    private TextView jam, hitung, pil;
    private List<String> poster = new ArrayList<>(), video = new ArrayList<>();
    /** Video yang tidak bisa diputar TV ini; dilewati sampai layar dibuka lagi. */
    private final List<String> rusak = new ArrayList<>();
    private View isian;
    private final Putaran putarPenuh = new Putaran(), putarArea = new Putaran();
    /** Detik awal dan suara untuk video yang akan digambar. */
    private int mulaiVideo;
    private boolean bunyikan;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            segar();
            handler.postDelayed(this, 1000);
        }
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        k = getResources().getDisplayMetrics().widthPixels / 1280f;
    }

    @Override protected void onResume() {
        super.onResume();
        if (Mode.saved(this) != Mode.MASJID) {
            finish();
            return;
        }
        tampak = true;
        // Layar penuh: bilah sistem tidak boleh menutupi teks berjalan.
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        teks = Bahasa.wrap(this);
        kunci = "";
        dibaca = -1;
        handler.post(tick);
    }

    @Override protected void onPause() {
        tampak = false;
        handler.removeCallbacks(tick);
        super.onPause();
    }

    // Layar masjid adalah beranda; Back tidak keluar.
    @SuppressWarnings("deprecation")
    @Override public void onBackPressed() { }

    @Override public boolean onKeyUp(int code, KeyEvent e) {
        if (code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_MENU) {
            startActivity(new Intent(this, MainActivity.class));
            return true;
        }
        return super.onKeyUp(code, e);
    }

    private void segar() {
        // Data dari HP atau jadwal baru dibaca ulang hanya bila berkasnya berubah.
        SharedPreferences p = Updater.prefs(this);
        long ubah = MasjidSimpan.berkas(this).lastModified() * 31 + MasjidSimpan.qris(this).lastModified() * 7
                + MasjidSimpan.folderPoster(this).lastModified() * 13 + MasjidSimpan.folderVideo(this).lastModified() * 17
                + Updater.file(this).lastModified() + p.getLong("panel_ubah", 0) * 19;
        if (ubah != dibaca) {
            dibaca = ubah;
            data = MasjidSimpan.baca(this);
            bawaan = KutipanBawaan.muat(this);
            jadwal = Schedule.parse(Updater.read(this));
            poster = MasjidSimpan.posters(this);
            video = MasjidSimpan.videos(this);
            video.removeAll(rusak);
            kunci = "";
        }
        LocalDateTime now = LocalDateTime.now(Negara.zona(this));
        MasjidJadwal.Keadaan s = MasjidJadwal.keadaan(jadwal, now, MasjidSimpan.atur(this));
        long detik = System.currentTimeMillis() / 1000;
        boolean biasa = s.fase == MasjidJadwal.Fase.BIASA;
        // Redup tidak pernah menutupi hitung mundur azan, iqomah, dan salat.
        boolean coba = biasa && System.currentTimeMillis() < MasjidSimpan.cobaSampai;
        String cobaKonten = coba ? MasjidSimpan.cobaKonten : null;
        MasjidData.Redup redup = !biasa || cobaKonten != null ? null : coba ? MasjidSimpan.cobaRedup : data.redupKini(jadwal, now);
        kolom = p.getBoolean("kolom", false);
        String layar = "utama", area = "";
        mulaiVideo = 0;
        if (cobaKonten != null) {
            List<String> satu = Tayang.jabarkan(Collections.singletonList(cobaKonten), poster, video, 1);
            if (!satu.isEmpty()) layar = satu.get(0);
        } else if (biasa && (redup == null || redup.gaya == MasjidData.Gaya.REDUP)
                && Tayang.boleh(jadwal, now, MasjidSimpan.angkaHp(this, 0), MasjidSimpan.angkaHp(this, 1))) {
            int kutipan = data.kutipanTayang(bawaan, detik).size();
            List<String> isi = Tayang.jabarkan(data.jadwalAktif ? data.isiKini(jadwal, now)
                    : Tayang.semua(p.getBoolean("tampil_kas", false), p.getBoolean("tampil_infak", false), poster, video), poster, video, kutipan);
            List<String> penuh = new ArrayList<>(), isiArea = new ArrayList<>();
            // Pada tata letak kolom, hanya kas dan infak yang selayar penuh; sisanya di area besar.
            for (String i : isi) (kolom && !i.equals("kas") && !i.equals("infak") ? isiArea : penuh).add(i);
            layar = putarPenuh.layar(Tayang.giliran(penuh, data.selingi || kolom), data.lama, detik);
            mulaiVideo = putarPenuh.berjalan(detik);
            if (!isiArea.isEmpty()) {
                area = putarArea.layar(isiArea, data.lama, detik);
                if (area.startsWith("video:")) mulaiVideo = putarArea.berjalan(detik);
            }
        }
        // Digambar ulang saat layar berganti; di antaranya cukup angka yang diperbarui.
        boolean hitungMundur = s.fase == MasjidJadwal.Fase.AZAN || s.fase == MasjidJadwal.Fase.IQOMAH;
        // Kutipan bawaan berganti tiap menit; layar lain (terutama video) tidak perlu digambar ulang.
        boolean adaKutipan = layar.startsWith("kutipan:") || area.startsWith("kutipan:");
        String baru = s.fase + "/" + s.salat + "/" + layar + "/" + area + "/" + now.toLocalDate()
                + "/" + (redup == null ? "" : redup.gaya + "" + redup.terang + (redup.gaya == MasjidData.Gaya.JAM ? now.getMinute() : ""))
                + "/" + (hitungMundur ? detik / Tayang.DETIK : 0) + "/" + (data.bawaan && adaKutipan ? detik / 60 : 0);
        if (!baru.equals(kunci)) {
            kunci = baru;
            warna(p.getBoolean("terang", false));
            String film = layar.startsWith("video:") ? layar : area;
            bunyikan = data.jadwalAktif && cobaKonten == null ? data.bersuara(film, jadwal, now) : data.suaraVideo;
            gambar(now, s, layar, area, redup);
        }
        if (jam != null) jam.setText(now.format(DateTimeFormatter.ofPattern("HH:mm")));
        if (hitung != null) hitung.setText(String.format(java.util.Locale.ROOT, "%02d:%02d", s.sisa / 60, s.sisa % 60));
        if (pil != null) {
            Schedule.Next n = jadwal.next(now);
            pil.setText(n == null ? teks.getString(R.string.jadwal_belum)
                    : teks.getString(R.string.azan_dalam, namaSalat(n.prayer, n.at), Schedule.hms(java.time.Duration.between(now, n.at))));
        }
        if (isian != null && s.total > 0) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) isian.getLayoutParams();
            lp.width = Math.round(800 * k * (s.total - s.sisa) / (float) s.total);
            isian.setLayoutParams(lp);
        }
        if (slide != null) slide.tampil(latar, null);
    }

    private void warna(boolean t) {
        terang = t;
        dasar = t ? Color.rgb(246, 241, 228) : Color.rgb(15, 42, 34);
        isi_ = t ? Color.argb(244, 255, 255, 255) : Color.argb(235, 23, 59, 48);
        aksen = t ? Color.rgb(140, 100, 30) : Color.rgb(217, 180, 106);
        teksW = t ? Color.rgb(23, 50, 42) : Color.rgb(246, 241, 228);
        diAksen = t ? Color.WHITE : Color.rgb(15, 42, 34);
        teduhW = t ? Color.argb(224, 246, 241, 228) : Color.argb(214, 8, 30, 23);
        chip = t ? Color.argb(240, 255, 255, 255) : Color.argb(230, 8, 30, 23);
        redupTeks = t ? Color.rgb(92, 88, 78) : Color.rgb(176, 184, 172);
    }

    private String namaSalat(Schedule.Prayer p, LocalDateTime pada) {
        if (p == Schedule.Prayer.DZUHUR && pada.getDayOfWeek() == DayOfWeek.FRIDAY) return teks.getString(R.string.jumat);
        return teks.getResources().getStringArray(R.array.salat)[p.ordinal()];
    }

    private void gambar(LocalDateTime now, MasjidJadwal.Keadaan s, String layar, String area, MasjidData.Redup redup) {
        panggung = new FrameLayout(this);
        jam = hitung = pil = null;
        isian = null;
        slide = null;
        panggung.setBackgroundColor(redup != null && redup.gaya != MasjidData.Gaya.REDUP ? Color.BLACK : s.fase == MasjidJadwal.Fase.SALAT ? Color.rgb(5, 13, 10) : dasar);
        setContentView(panggung);
        switch (s.fase) {
            case AZAN:
                mundur(now, "الأذان", teks.getString(R.string.menuju_azan, namaSalat(s.salat, s.pada)), s,
                        s.pada.toLocalTime(),
                        teks.getString(R.string.pesan_azan));
                break;
            case IQOMAH:
                mundur(now, "الإقامة", teks.getString(R.string.menuju_iqomah, namaSalat(s.salat, s.pada)), s,
                        s.pada.plusSeconds(s.total).toLocalTime(),
                        teks.getString(R.string.pesan_iqomah));
                break;
            case SALAT:
                salat();
                break;
            case JUMAT:
                jumat(now, s);
                break;
            default:
                if (redup != null && redup.gaya == MasjidData.Gaya.GELAP) break;
                if (redup != null && redup.gaya == MasjidData.Gaya.JAM) malam(now);
                else if (layar.equals("kas")) kas();
                else if (layar.equals("infak")) infak();
                else if (layar.startsWith("poster:")) {
                    poster(layar.substring(7), 0, 0, 1280, 606);
                    pita(now);
                } else if (layar.startsWith("video:")) {
                    video(layar.substring(6), 0, 0, 1280, 606);
                    pita(now);
                } else if (layar.startsWith("kutipan:")) {
                    foto();
                    kutipan(Integer.parseInt(layar.substring(8)), 90, 60, 1100, 500, 46);
                    pita(now);
                } else if (kolom) berkolom(now, area);
                else utama(now);
                if (redup != null && redup.gaya == MasjidData.Gaya.REDUP) {
                    View gelap = new View(this);
                    gelap.setBackgroundColor(Color.argb(Math.round(255 * (100 - redup.terang) / 100f), 0, 0, 0));
                    panggung.addView(gelap, new FrameLayout.LayoutParams(-1, -1));
                }
        }
    }

    /** Video diputar berulang sampai gilirannya habis; lamanya sudah dihitung di urutan tayang. */
    private void video(String nama, int left, int top, int lebar, int tinggi) {
        kotak(left, top, lebar, tinggi, Color.BLACK, 0, 0);
        FrameLayout wadah = letak(new FrameLayout(this), left, top, lebar, tinggi);
        android.widget.VideoView v = new android.widget.VideoView(this);
        boolean suara = bunyikan;
        int dari = mulaiVideo;
        if (!suara) v.setAudioFocusRequest(android.media.AudioManager.AUDIOFOCUS_NONE);
        v.setOnPreparedListener(m -> {
            if (!suara) m.setVolume(0, 0);
            m.setLooping(true);
            // Layar digambar ulang di tengah video: lanjutkan, jangan mengulang.
            if (dari > 1) v.seekTo(dari * 1000);
            v.start();
        });
        v.setOnErrorListener((m, a, b) -> {
            rusak.add(nama);
            dibaca = -1;
            return true;
        });
        v.setVideoPath(new File(MasjidSimpan.folderVideo(this), nama).getPath());
        wadah.addView(v, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
    }

    // Redup malam: hanya jam samar, posisinya bergeser tiap menit agar tidak membekas di layar.
    private void malam(LocalDateTime now) {
        int menit = now.getMinute();
        jam = tulis("", 240 + menit % 7 * 80, 160 + menit % 5 * 70, 320, 100, 80, Color.rgb(92, 88, 78), 200, Gravity.CENTER_HORIZONTAL);
    }

    // Jadwal ringkas di bawah poster dan kutipan, agar waktu salat tetap terlihat.
    private void pita(LocalDateTime now) {
        kotak(0, 606, 1280, 56, chip, 0, 0);
        jam = tulis("", 24, 606, 150, 56, 34, teksW, 600, Gravity.START);
        LocalTime[] t = jadwal.times(now.toLocalDate());
        Schedule.Next n = jadwal.next(now);
        for (Schedule.Prayer q : Schedule.Prayer.values()) {
            int i = q.ordinal(), left = 190 + i * 215;
            boolean sorot = n != null && n.prayer == q;
            if (sorot) kotak(left, 612, 205, 44, aksen, 0, 22);
            tulis(teks.getResources().getStringArray(R.array.salat)[i] + "  " + (t == null ? "--:--" : t[i].toString()),
                    left, 606, 205, 56, 24, sorot ? diAksen : teksW, 500, Gravity.CENTER_HORIZONTAL);
        }
        jalan();
    }

    private void jalan() {
        kotak(0, 662, 1280, 58, aksen, 0, 0);
        letak(new TeksJalan(this, data.teks.isEmpty() ? teks.getString(R.string.teks_jalan_bawaan) : data.teks,
                24 * k, diAksen, getResources().getFont(R.font.outfit), 90 * k), 0, 662, 1280, 58);
    }

    private void poster(String nama, int left, int top, int lebar, int tinggi) {
        ImageView v = new ImageView(this);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Bitmap b = gambarKecil(new File(MasjidSimpan.folderPoster(this), nama).getPath(), 1280);
        if (b != null) v.setImageBitmap(b);
        letak(v, left, top, lebar, tinggi);
    }

    private void kutipan(int i, int left, int top, int lebar, int tinggi, int ukuran) {
        List<MasjidData.Kutipan> aktif = data.kutipanTayang(bawaan, System.currentTimeMillis() / 1000);
        if (i >= aktif.size()) return;
        MasjidData.Kutipan q = aktif.get(i);
        TextView t = tulis(KutipanBawaan.satukanArab(q.isi), left, top, lebar, tinggi - 60, ukuran, teksW, 300, Gravity.CENTER_HORIZONTAL);
        t.setSingleLine(false);
        t.setEllipsize(null);
        // Kutipan panjang mengecil sampai muat.
        t.setAutoSizeTextTypeUniformWithConfiguration(Math.round(18 * k), Math.round(ukuran * k), 1, TypedValue.COMPLEX_UNIT_PX);
        // Nama terjemahan, versi, dan sumber wajib tampil utuh (syarat QuranEnc dan HadeethEnc).
        muatSatuBaris(tulis(q.sumber, left, top + tinggi - 52, lebar, 44, 26, aksen, 600, Gravity.CENTER_HORIZONTAL));
    }

    private void kepala(LocalDateTime now, int lebarNama) {
        tulis(data.nama.isEmpty() ? teks.getString(R.string.nama_masjid) : data.nama, 56, 26, lebarNama, 52, 40, aksen, 600, Gravity.START);
        tulis(data.alamat.isEmpty() ? teks.getString(R.string.isi_dari_hp) : data.alamat, 56, 80, lebarNama, 30, 22, teksW, 300, Gravity.START);
        tulis(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Bahasa.locale(this))), 724, 26, 500, 46, 30, teksW, 500, Gravity.END);
        String[] bulan = teks.getResources().getStringArray(R.array.bulan_hijriah);
        tulis(Hijri.label(now.toLocalDate(), Hijri.saved(this), bulan), 724, 74, 500, 34, 24, aksen, 400, Gravity.END);
    }

    private void utama(LocalDateTime now) {
        foto();
        kepala(now, 660);
        jam = tulis("", 0, 112, 1280, 190, 170, teksW, 200, Gravity.CENTER_HORIZONTAL);

        Hijri.Hitung momen = Hijri.terdekat(now.toLocalDate(), Hijri.saved(this));
        if (momen != null && momen.hari > 0)
            momen(56, teks.getResources().getStringArray(R.array.momen)[momen.momen.ordinal()], momen.hari);
        int ramadan = Hijri.hariKeRamadan(now.toLocalDate(), Hijri.saved(this));
        if (ramadan > 0) momen(1004, teks.getString(R.string.ramadan), ramadan);

        kotak(350, 306, 580, 58, aksen, 0, 29);
        pil = tulis("", 350, 306, 580, 58, 30, diAksen, 600, Gravity.CENTER_HORIZONTAL);
        muatSatuBaris(pil);

        LocalTime[] x = jadwal.extras(now.toLocalDate()), t = jadwal.times(now.toLocalDate());
        if (x != null) {
            int[] nama = { R.string.imsak, R.string.terbit, R.string.dhuha };
            String[] arab = { "الإمساك", "الشروق", "الضحى" };
            for (int i = 0; i < 3; i++) {
                int left = 170 + i * 320;
                kotak(left, 378, 300, 50, chip, aksen, 25);
                tulis(teks.getString(nama[i]), left + 24, 378, 96, 50, 22, aksen, 500, Gravity.START);
                tulis(arab[i], left + 112, 378, 86, 50, 20, redupTeks, 400, Gravity.CENTER_HORIZONTAL);
                tulis(x[i].toString(), left + 192, 378, 86, 50, 26, teksW, 600, Gravity.END);
            }
        }
        Schedule.Next n = jadwal.next(now);
        MasjidJadwal.Atur a = MasjidSimpan.atur(this);
        boolean jumat = now.getDayOfWeek() == DayOfWeek.FRIDAY;
        for (Schedule.Prayer p : Schedule.Prayer.values()) {
            int i = p.ordinal(), left = 56 + i * 238;
            boolean sorot = n != null && n.prayer == p;
            int isiKartu = !sorot ? isi_ : terang ? WARNA[i] : aksen;
            lengkung(left, 440, 216, 208, isiKartu, terang ? WARNA[i] : aksen, 14);
            if (terang && !sorot) lengkung(left, 440, 216, 96, WARNA[i], 0, 0);
            int warna = sorot ? diAksen : teksW;
            boolean kartuJumat = jumat && p == Schedule.Prayer.DZUHUR;
            tulis(ARAB[i], left, 456, 216, 44, 28, terang ? Color.WHITE : warna, 400, Gravity.CENTER_HORIZONTAL);
            tulis(kartuJumat ? teks.getString(R.string.jumat) : teks.getResources().getStringArray(R.array.salat)[i],
                    left, terang && !sorot ? 500 : 504, 216, 36, 28, terang && !sorot ? Color.WHITE : warna, 500, Gravity.CENTER_HORIZONTAL);
            tulis(t == null ? "--:--" : t[i].toString(), left, 540, 216, 70, 58, warna, 600, Gravity.CENTER_HORIZONTAL);
            if (!kartuJumat)
                tulis(teks.getString(R.string.iqomah_menit, a.iqomah(p)), left, 612, 216, 28, 18,
                        sorot ? diAksen : aksen, 400, Gravity.CENTER_HORIZONTAL);
        }
        jalan();
    }

    /** Tata letak kedua: jadwal berderet di kiri, area besar di kanan untuk poster, kutipan, atau foto. */
    private void berkolom(LocalDateTime now, String area) {
        foto();
        kepala(now, 660);
        jam = tulis("", 32, 112, 360, 80, 76, teksW, 300, Gravity.CENTER_HORIZONTAL);
        LocalTime[] x = jadwal.extras(now.toLocalDate()), t = jadwal.times(now.toLocalDate());
        if (x != null)
            tulis(teks.getString(R.string.imsak) + " " + x[0] + "   " + teks.getString(R.string.terbit) + " " + x[1]
                    + "   " + teks.getString(R.string.dhuha) + " " + x[2], 32, 196, 360, 30, 17, aksen, 500, Gravity.CENTER_HORIZONTAL);
        Schedule.Next n = jadwal.next(now);
        MasjidJadwal.Atur a = MasjidSimpan.atur(this);
        boolean jumat = now.getDayOfWeek() == DayOfWeek.FRIDAY;
        for (Schedule.Prayer p : Schedule.Prayer.values()) {
            int i = p.ordinal(), top = 232 + i * 85;
            boolean sorot = n != null && n.prayer == p;
            kotak(32, top, 360, 78, !sorot ? isi_ : terang ? WARNA[i] : aksen, 0, 14);
            if (terang && !sorot) kotak(44, top + 14, 8, 50, WARNA[i], 0, 4);
            int warna = sorot ? diAksen : teksW;
            boolean kartuJumat = jumat && p == Schedule.Prayer.DZUHUR;
            tulis(kartuJumat ? teks.getString(R.string.jumat) : teks.getResources().getStringArray(R.array.salat)[i],
                    68, top + 8, 180, 38, 28, warna, 600, Gravity.START);
            if (!kartuJumat) {
                tulis(ARAB[i], 180, top + 10, 80, 34, 18, sorot ? diAksen : aksen, 400, Gravity.CENTER_HORIZONTAL);
                tulis(teks.getString(R.string.iqomah_menit, a.iqomah(p)),
                        68, top + 46, 200, 24, 16, sorot ? diAksen : aksen, 400, Gravity.START);
            }
            tulis(t == null ? "--:--" : t[i].toString(), 220, top, 156, 78, 46, warna, 600, Gravity.END);
        }
        kotak(424, 116, 824, 52, aksen, 0, 26);
        pil = tulis("", 424, 116, 824, 52, 28, diAksen, 600, Gravity.CENTER_HORIZONTAL);
        muatSatuBaris(pil);
        StringBuilder m = new StringBuilder();
        Hijri.Hitung momen = Hijri.terdekat(now.toLocalDate(), Hijri.saved(this));
        if (momen != null && momen.hari > 0)
            m.append(teks.getResources().getStringArray(R.array.momen)[momen.momen.ordinal()])
                    .append(": ").append(momen.hari).append(' ').append(teks.getString(R.string.hari_lagi));
        int ramadan = Hijri.hariKeRamadan(now.toLocalDate(), Hijri.saved(this));
        if (ramadan > 0) m.append(m.length() == 0 ? "" : "   •   ").append(teks.getString(R.string.ramadan))
                .append(": ").append(ramadan).append(' ').append(teks.getString(R.string.hari_lagi));
        tulis(m.toString(), 424, 176, 824, 30, 20, aksen, 500, Gravity.CENTER_HORIZONTAL);
        if (area.startsWith("video:")) video(area.substring(6), 424, 214, 824, 436);
        else if (area.startsWith("poster:")) poster(area.substring(7), 424, 214, 824, 436);
        else if (area.startsWith("kutipan:")) {
            kotak(424, 214, 824, 436, isi_, aksen, 18);
            kutipan(Integer.parseInt(area.substring(8)), 460, 238, 752, 396, 36);
        }
        jalan();
    }

    /** Teks panjang ("jadwal belum terunduh") dikecilkan, bukan dipotong. */
    private void muatSatuBaris(TextView v) {
        int besar = Math.round(v.getTextSize());
        // Ukuran otomatis tidak bekerja pada setSingleLine; batasi satu baris dengan cara ini.
        v.setSingleLine(false);
        v.setMaxLines(1);
        v.setAutoSizeTextTypeUniformWithConfiguration(Math.max(1, besar / 2), Math.max(2, besar), 1,
                TypedValue.COMPLEX_UNIT_PX);
    }

    private void momen(int left, String nama, int hari) {
        kotak(left, 146, 220, 132, isi_, aksen, 16);
        tulis(nama, left + 6, 158, 208, 28, 20, aksen, 500, Gravity.CENTER_HORIZONTAL);
        tulis(String.valueOf(hari), left, 188, 220, 56, 46, teksW, 600, Gravity.CENTER_HORIZONTAL);
        tulis(teks.getString(R.string.hari_lagi), left, 244, 220, 26, 18, teksW, 300, Gravity.CENTER_HORIZONTAL);
    }

    private void mundur(LocalDateTime now, String arab, String judul, MasjidJadwal.Keadaan s,
            java.time.LocalTime sasaran, String pesan) {
        tulis(arab, 0, 22, 1280, 64, 46, aksen, 700, Gravity.CENTER_HORIZONTAL);
        tulis(judul + "  •  " + sasaran, 0, 88, 1280, 52, 40, teksW, 500, Gravity.CENTER_HORIZONTAL);
        hitung = tulis("", 0, 138, 1280, 196, 176, teksW, 300, Gravity.CENTER_HORIZONTAL);
        hitung.setFontFeatureSettings("tnum");
        kotak(240, 342, 800, 12, terang ? Color.argb(46, 23, 50, 42) : Color.argb(46, 246, 241, 228), 0, 6);
        isian = kotak(240, 342, 1, 12, aksen, 0, 6);
        // Ikon dan ajakan ditaruh di tengah sebagai satu kesatuan, berapa pun panjang bahasanya.
        TextView ajakan = tulis(teks.getString(R.string.senyapkan_hp), 0, 368, 1000, 52, 30, teksW, 500, Gravity.START);
        int lebar = (int) Math.ceil(ajakan.getPaint().measureText(ajakan.getText().toString()) / k) + 4;
        int kiri = (1280 - (56 + 18 + lebar)) / 2;
        letak(new IkonSenyap(this, teksW), kiri, 366, 56, 56);
        ((FrameLayout.LayoutParams) ajakan.getLayoutParams()).leftMargin = Math.round((kiri + 74) * k);
        kotak(120, 434, 1040, 2, aksen, 0, 0);
        List<MasjidData.Kutipan> aktif = data.kutipanTayang(bawaan, System.currentTimeMillis() / 1000);
        // Kutipan yang terlalu panjang dilewati, agar hurufnya tetap terbaca dari saf belakang.
        List<Integer> muat = new ArrayList<>();
        for (int i = 0; i < aktif.size(); i++) if (aktif.get(i).isi.length() <= 330) muat.add(i);
        if (muat.isEmpty()) tulis(pesan, 40, 530, 1200, 60, 40, aksen, 400, Gravity.CENTER_HORIZONTAL);
        else kutipan(muat.get((int) (System.currentTimeMillis() / 1000 / Tayang.DETIK % muat.size())), 50, 446, 1180, 268, 38);
        jam = tulis("", 1060, 30, 180, 48, 32, redupTeks, 400, Gravity.END);
    }

    private void salat() {
        tulis("سَوُّوا صُفُوفَكُمْ", 0, 160, 1280, 110, 64, Color.rgb(184, 155, 98), 400, Gravity.CENTER_HORIZONTAL);
        tulis(teks.getString(R.string.luruskan_saf), 0, 300, 1280, 60, 40, Color.rgb(201, 196, 184), 300, Gravity.CENTER_HORIZONTAL);
        tulis(teks.getString(R.string.senyapkan_hp), 0, 376, 1280, 44, 28, Color.rgb(142, 138, 128), 300, Gravity.CENTER_HORIZONTAL);
        jam = tulis("", 980, 648, 260, 48, 34, Color.rgb(111, 108, 100), 300, Gravity.END);
    }

    private void jumat(LocalDateTime now, MasjidJadwal.Keadaan s) {
        foto();
        tulis("الجمعة", 0, 56, 1280, 96, 60, aksen, 700, Gravity.CENTER_HORIZONTAL);
        tulis(teks.getString(R.string.salat_jumat, s.pada.toLocalTime().toString()), 0, 158, 1280, 54, 40, teksW, 500,
                Gravity.CENTER_HORIZONTAL);
        String[] bulan = teks.getResources().getStringArray(R.array.bulan_hijriah);
        tulis(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Bahasa.locale(this))) + "  •  "
                + Hijri.label(now.toLocalDate(), Hijri.saved(this), bulan), 0, 214, 1280, 36, 24, aksen, 400, Gravity.CENTER_HORIZONTAL);
        String[] peran = { teks.getString(R.string.khatib), teks.getString(R.string.imam), teks.getString(R.string.muazin) };
        String[] nama = { data.khatib, data.imam, data.muazin };
        for (int i = 0; i < 3; i++) {
            int left = 140 + i * 340;
            kotak(left, 296, 320, 150, isi_, aksen, 16);
            tulis(peran[i], left, 318, 320, 32, 22, aksen, 400, Gravity.CENTER_HORIZONTAL);
            tulis(nama[i].isEmpty() ? "-" : nama[i], left + 12, 366, 296, 52, 30, teksW, 500, Gravity.CENTER_HORIZONTAL);
        }
        tulis(teks.getString(R.string.harap_tenang), 0, 512, 1280, 62, 44, teksW, 600, Gravity.CENTER_HORIZONTAL);
        tulis(teks.getString(R.string.pesan_khutbah), 0, 586, 1280, 42, 26, aksen, 300, Gravity.CENTER_HORIZONTAL);
    }

    private void kas() {
        tulis(teks.getString(R.string.laporan_kas), 64, 40, 800, 54, 42, aksen, 600, Gravity.START);
        tulis(data.periode, 64, 96, 800, 32, 22, teksW, 300, Gravity.START);
        jam = tulis("", 880, 50, 336, 48, 36, teksW, 300, Gravity.END);
        String[] judul = { teks.getString(R.string.saldo_awal), teks.getString(R.string.pemasukan), teks.getString(R.string.pengeluaran) };
        long[] nilai = { data.saldoAwal, data.masuk(), data.keluar() };
        for (int i = 0; i < 3; i++) {
            int left = 64 + i * 390;
            kotak(left, 156, 372, 128, isi_, aksen, 16);
            tulis(judul[i], left, 172, 372, 32, 22, aksen, 400, Gravity.CENTER_HORIZONTAL);
            tulis(MasjidData.uang(data.mataUang, nilai[i]), left + 8, 212, 356, 56, 36, teksW, 500, Gravity.CENTER_HORIZONTAL);
        }
        kotak(64, 306, 1152, 250, isi_, aksen, 16);
        // Empat transaksi terakhir yang diisi.
        int awal = Math.max(0, data.transaksi.size() - 4);
        for (int i = awal; i < data.transaksi.size(); i++) {
            MasjidData.Transaksi t = data.transaksi.get(i);
            int top = 326 + (i - awal) * 54;
            tulis(t.ket, 96, top, 660, 48, 28, teksW, 300, Gravity.START);
            tulis((t.jumlah < 0 ? "− " : "+ ") + MasjidData.uang(data.mataUang, Math.abs(t.jumlah)), 784, top, 400, 48, 28,
                    t.jumlah < 0 ? aksen : teksW, 500, Gravity.END);
        }
        kotak(64, 578, 1152, 100, aksen, 0, 16);
        tulis(teks.getString(R.string.saldo_akhir), 96, 578, 500, 100, 34, diAksen, 500, Gravity.START);
        tulis(MasjidData.uang(data.mataUang, data.saldoAkhir()), 584, 578, 600, 100, 52, diAksen, 600, Gravity.END);
    }

    private void infak() {
        tulis(teks.getString(R.string.infak_sedekah), 0, 40, 1280, 56, 42, aksen, 600, Gravity.CENTER_HORIZONTAL);
        tulis(data.nama, 0, 98, 1280, 32, 22, teksW, 300, Gravity.CENTER_HORIZONTAL);
        kotak(152, 160, 440, 496, Color.rgb(246, 241, 228), 0, 16);
        ImageView qris = new ImageView(this);
        qris.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Bitmap b = gambarKecil(MasjidSimpan.qris(this).getPath(), 800);
        if (b != null) qris.setImageBitmap(b);
        letak(qris, 182, 176, 380, 396);
        tulis(teks.getString(b == null ? R.string.foto_qris : R.string.pindai_infak), 152, 582, 440, 48, 28, Color.rgb(15, 42, 34), 600,
                Gravity.CENTER_HORIZONTAL);
        kotak(640, 160, 488, 496, isi_, aksen, 16);
        tulis(teks.getString(R.string.transfer_rekening), 680, 196, 408, 36, 26, aksen, 400, Gravity.START);
        tulis(data.bank, 680, 272, 408, 46, 34, teksW, 500, Gravity.START);
        tulis(data.rekening, 680, 330, 432, 72, 44, teksW, 300, Gravity.START);
        if (!data.atasNama.isEmpty()) tulis(teks.getString(R.string.atas_nama, data.atasNama), 680, 414, 408, 42, 24, teksW, 300, Gravity.START);
        tulis(teks.getString(R.string.amal_jariyah), 680, 540, 408, 36, 24, aksen, 400, Gravity.START);
        tulis("جَزَاكُمُ اللهُ خَيْرًا", 680, 582, 408, 48, 26, teksW, 400, Gravity.START);
    }

    private static Bitmap gambarKecil(String path, int sisi) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, o);
        if (o.outWidth <= 0) return null;
        o.inSampleSize = 1;
        while (Math.max(o.outWidth, o.outHeight) / (o.inSampleSize * 2) >= sisi) o.inSampleSize *= 2;
        o.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(path, o);
    }

    private void foto() {
        latar = new ImageView(this);
        latar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        panggung.addView(latar, new FrameLayout.LayoutParams(-1, -1));
        View teduh = new View(this);
        teduh.setBackgroundColor(teduhW);
        panggung.addView(teduh, new FrameLayout.LayoutParams(-1, -1));
        slide = new Slide(this);
    }

    private <V extends View> V letak(V v, int left, int top, int lebar, int tinggi) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.round(lebar * k), Math.round(tinggi * k));
        lp.leftMargin = Math.round(left * k);
        lp.topMargin = Math.round(top * k);
        panggung.addView(v, lp);
        return v;
    }

    // Kartu berbentuk lengkung pintu masjid.
    private void lengkung(int left, int top, int lebar, int tinggi, int isi, int garis, int bawah) {
        View v = kotak(left, top, lebar, tinggi, isi, garis, 0);
        float r = lebar / 2f * k, b = bawah * k;
        ((GradientDrawable) v.getBackground()).setCornerRadii(new float[] { r, r, r, r, b, b, b, b });
    }

    private View kotak(int left, int top, int lebar, int tinggi, int isi, int garis, int sudut) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(isi);
        g.setCornerRadius(sudut * k);
        if (garis != 0) g.setStroke(Math.round(2 * k), garis);
        View v = new View(this);
        v.setBackground(g);
        return letak(v, left, top, lebar, tinggi);
    }

    private TextView tulis(String isi, int left, int top, int lebar, int tinggi, int ukuran, int warna, int tebal, int arah) {
        TextView t = new TextView(this);
        t.setTypeface(getResources().getFont(R.font.outfit));
        t.setFontVariationSettings("'wght' " + tebal);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, ukuran * k);
        t.setTextColor(warna);
        t.setText(isi);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setIncludeFontPadding(false);
        t.setGravity(arah | Gravity.CENTER_VERTICAL);
        return letak(t, left, top, lebar, tinggi);
    }

    /** Ikon telepon genggam dicoret. */
    private static final class IkonSenyap extends View {
        private final Paint cat = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int warna;

        IkonSenyap(Context c, int warna) {
            super(c);
            this.warna = warna;
        }

        @Override protected void onDraw(Canvas g) {
            float u = getWidth() / 56f;
            cat.setStyle(Paint.Style.STROKE);
            cat.setStrokeCap(Paint.Cap.ROUND);
            cat.setStrokeWidth(4 * u);
            cat.setColor(warna);
            g.drawRoundRect(17 * u, 6 * u, 39 * u, 50 * u, 5 * u, 5 * u, cat);
            g.drawLine(25 * u, 43 * u, 31 * u, 43 * u, cat);
            cat.setColor(Color.rgb(214, 69, 65));
            cat.setStrokeWidth(5 * u);
            g.drawLine(8 * u, 8 * u, 48 * u, 48 * u, cat);
        }
    }
}
