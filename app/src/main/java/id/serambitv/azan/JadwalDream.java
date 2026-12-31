package id.serambitv.azan;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.service.dreams.DreamService;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.VideoView;

import java.io.File;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Screensaver: jam besar, tanggal, kota, jadwal hari ini, dan hitung mundur ke salat berikutnya. */
public class JadwalDream extends DreamService {
    /** Konteks berbahasa pilihan, diperbarui tiap menit. */
    private Context teks;
    /** Kartu untuk lima salat (urutan Schedule.Prayer); kartu 0 adalah imsak. */
    private static final int[] PRAYER_CARD = { 1, 2, 3, 4, 5 };
    private static final int GREEN = Color.rgb(31, 138, 84);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TextView[] names = new TextView[6];
    private final TextView[] times = new TextView[6];
    private final LinearLayout[] cards = new LinearLayout[6];
    private ImageView background;
    private Slide slide;
    private TextView kredit;
    private LinearLayout bawah;
    private final TextView[] pil = new TextView[2];
    private static final String[] ARAB = { "الإمساك", "الفجر", "الظهر", "العصر", "المغرب", "العشاء" };
    private LinearLayout page, row;
    private TextView clock, date, countdown, events, ramadan;
    private Typeface font;
    private Schedule schedule;
    private int minute = -1;
    private VideoView video;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            update();
            // Tepat di awal detik berikutnya, agar hitung mundur tidak melompat.
            handler.postDelayed(this, 1000 - System.currentTimeMillis() % 1000);
        }
    };

    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setFullscreen(true);
        setInteractive(false);
        setScreenBright(true);
        font = getResources().getFont(R.font.outfit);

        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER);
        clock = text(page, 130, Color.WHITE, 400);
        date = text(page, 20, Color.LTGRAY, 300);

        row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(32), 0, 0);
        for (int i = 0; i < 6; i++) {
            cards[i] = new LinearLayout(this);
            cards[i].setOrientation(LinearLayout.VERTICAL);
            cards[i].setPadding(0, dp(22), 0, dp(12));
            text(cards[i], 18, Color.WHITE, 400).setText(ARAB[i]);
            names[i] = text(cards[i], 16, Color.LTGRAY, 300);
            times[i] = text(cards[i], 30, Color.WHITE, 300);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(132), -2);
            lp.setMargins(dp(4), 0, dp(4), 0);
            row.addView(cards[i], lp);
        }
        // Kartu yang disorot membesar, puncak lengkungnya jangan terpotong.
        row.setClipChildren(false);
        row.setClipToPadding(false); // tanpa ini sisi atas padding tetap memotong
        page.setClipChildren(false);
        page.addView(row);

        // Saat Ramadan imsak dan berbuka pindah ke bawah waktu salat, sebagai pil.
        bawah = new LinearLayout(this);
        bawah.setGravity(Gravity.CENTER);
        bawah.setPadding(0, dp(12), 0, 0);
        for (int i = 0; i < 2; i++) {
            pil[i] = new TextView(this);
            pil[i].setTypeface(font);
            pil[i].setFontVariationSettings("'wght' 500");
            pil[i].setTextSize(22);
            pil[i].setPadding(dp(24), dp(8), dp(24), dp(8));
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(30));
            g.setStroke(dp(1), Color.rgb(218, 180, 106));
            g.setColor(i == 0 ? Color.argb(220, 23, 59, 48) : Color.rgb(218, 180, 106));
            pil[i].setBackground(g);
            pil[i].setTextColor(i == 0 ? Color.WHITE : Color.rgb(16, 42, 34));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.setMargins(dp(8), 0, dp(8), 0);
            bawah.addView(pil[i], lp);
        }
        page.addView(bawah);

        countdown = text(page, 30, Color.WHITE, 400);
        countdown.setPadding(0, dp(18), 0, 0);
        countdown.setFontFeatureSettings("tnum");
        // Foto di belakang, diredupkan agar jam dan jadwal tetap terbaca.
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        background = new ImageView(this);
        background.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(background, new FrameLayout.LayoutParams(-1, -1));
        File clip = Latar.video(this, Latar.saved(this));
        if (clip != null) {
            video = new VideoView(this);
            // Tanpa suara dan tanpa merebut audio dari aplikasi lain.
            video.setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE);
            video.setOnPreparedListener(p -> {
                p.setVolume(0, 0);
                p.setLooping(true);
                video.start();
            });
            // Video rusak: kembali ke foto.
            video.setOnErrorListener((p, what, extra) -> {
                video.setVisibility(View.GONE);
                video = null;
                slide.tampil(background, kredit);
                return true;
            });
            video.setVideoPath(clip.getPath());
            root.addView(video, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        }
        View shade = new View(this);
        shade.setBackgroundColor(Color.argb(140, 0, 0, 0));
        root.addView(shade, new FrameLayout.LayoutParams(-1, -1));
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));
        events = text(page, 18, Color.LTGRAY, 300);
        events.setPadding(0, dp(12), 0, 0);
        // Hitung mundur Ramadan di pojok kanan atas; hilang selama Ramadan.
        ramadan = new TextView(this);
        ramadan.setTypeface(font);
        ramadan.setFontVariationSettings("'wght' 600");
        ramadan.setTextSize(16);
        ramadan.setTextColor(Color.rgb(16, 42, 34));
        ramadan.setPadding(dp(16), dp(8), dp(16), dp(8));
        GradientDrawable pil = new GradientDrawable();
        pil.setColor(Color.rgb(218, 180, 106));
        pil.setCornerRadius(dp(24));
        ramadan.setBackground(pil);
        FrameLayout.LayoutParams pojok = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
        pojok.setMargins(0, dp(28), dp(32), 0);
        root.addView(ramadan, pojok);
        kredit = new TextView(this);
        kredit.setTextSize(11);
        kredit.setTextColor(Color.LTGRAY);
        FrameLayout.LayoutParams sudut = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
        sudut.setMargins(0, 0, dp(24), dp(10));
        root.addView(kredit, sudut);
        setContentView(root);
        slide = new Slide(this);
    }

    @Override public void onDreamingStarted() {
        minute = -1;
        handler.post(tick);
    }

    @Override public void onDreamingStopped() {
        handler.removeCallbacks(tick);
    }

    private void update() {
        LocalDateTime now = LocalDateTime.now(Negara.zona(this));
        if (now.getMinute() != minute) {
            minute = now.getMinute();
            schedule = Schedule.parse(Updater.read(this));
            teks = Bahasa.wrap(this);
            updateMinute(now);
        }
        if (video == null) slide.tampil(background, kredit);
        countdown.setText(ibadah() ? menuju(this, teks, schedule, now) : "");
    }

    /** "Menuju Maghrib 01:47:24", atau kosong bila jadwalnya belum ada. Dipakai juga oleh beranda. */
    static String menuju(Context c, Context teks, Schedule jadwal, LocalDateTime now) {
        Schedule.Next next = jadwal == null ? null : jadwal.next(now);
        if (next == null) return "";
        String target = teks.getResources().getStringArray(R.array.salat)[next.prayer.ordinal()];
        LocalDateTime at = next.at;
        // Saat Ramadan: hitung mundur ke imsak sebelum subuh, dan "berbuka" menjelang maghrib.
        if (Hijri.isRamadan(at.toLocalDate(), Hijri.saved(c))) {
            LocalTime[] extra = jadwal.extras(at.toLocalDate());
            if (next.prayer == Schedule.Prayer.SUBUH && extra != null && now.isBefore(at.toLocalDate().atTime(extra[0]))) {
                target = teks.getString(R.string.imsak);
                at = at.toLocalDate().atTime(extra[0]);
            } else if (next.prayer == Schedule.Prayer.MAGHRIB) {
                target = teks.getString(R.string.berbuka);
            }
        }
        return teks.getString(R.string.menuju, target, Schedule.hms(Duration.between(now, at)));
    }

    private void updateMinute(LocalDateTime now) {
        clock.setText(now.format(DateTimeFormatter.ofPattern("HH:mm")));
        // Mode Umum: hanya jam, tanggal, dan foto.
        boolean ibadah = ibadah();
        row.setVisibility(ibadah ? View.VISIBLE : View.GONE);
        countdown.setVisibility(ibadah ? View.VISIBLE : View.GONE);
        events.setVisibility(ibadah ? View.VISIBLE : View.GONE);
        int hari = ibadah ? Hijri.hariKeRamadan(now.toLocalDate(), Hijri.saved(this)) : -1;
        ramadan.setVisibility(hari > 0 ? View.VISIBLE : View.GONE);
        if (hari > 0) ramadan.setText(teks.getResources().getQuantityString(R.plurals.ramadan_lagi, hari, hari));
        bawah.setVisibility(View.GONE);
        if (!ibadah) {
            date.setText(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Bahasa.locale(this))));
            geser();
            return;
        }
        String city = Negara.wilayah(Updater.prefs(this));
        date.setText(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Bahasa.locale(this)))
                + "  \u00b7  " + Hijri.label(now.toLocalDate(), Hijri.saved(this), teks.getResources().getStringArray(R.array.bulan_hijriah))
                + "  \u00b7  " + (city.isEmpty() ? teks.getString(R.string.lokasi_belum) : city));

        events.setText(momen(now.toLocalDate()));
        LocalTime[] today = schedule.times(now.toLocalDate());
        LocalTime[] extra = schedule.extras(now.toLocalDate());
        Schedule.Next next = schedule.next(now);
        for (int i = 0; i < 6; i++) names[i].setText(nama(i));
        for (int i = 0; i < 5; i++) times[PRAYER_CARD[i]].setText(today == null ? "--:--" : today[i].toString());
        times[0].setText(extra == null ? "--:--" : extra[0].toString());

        boolean puasa = Hijri.isRamadan(now.toLocalDate(), Hijri.saved(this));
        cards[0].setVisibility(puasa ? View.GONE : View.VISIBLE);
        bawah.setVisibility(puasa && extra != null && today != null ? View.VISIBLE : View.GONE);
        if (puasa && extra != null && today != null) {
            pil[0].setText(ARAB[0] + "  " + nama(0) + "  " + extra[0]);
            pil[1].setText("الإفطار  " + teks.getString(R.string.berbuka) + "  " + today[Schedule.Prayer.MAGHRIB.ordinal()]);
        }
        int spot = next == null ? -1 : PRAYER_CARD[next.prayer.ordinal()];
        // Lewat Isya, yang disorot adalah Subuh besok beserta jamnya.
        if (spot >= 0) times[spot].setText(next.at.toLocalTime().toString());
        for (int i = 0; i < 6; i++) {
            boolean on = i == spot;
            GradientDrawable box = new GradientDrawable();
            box.setColor(on ? GREEN : Color.argb(170, 20, 20, 20));
            // Lengkung serambi: atas bulat, bawah hampir siku.
            float a = dp(66), b = dp(10);
            box.setCornerRadii(new float[] { a, a, a, a, b, b, b, b });
            cards[i].setBackground(box);
            names[i].setTextColor(on ? Color.WHITE : Color.LTGRAY);
            cards[i].setScaleX(on ? 1.08f : 1f);
            cards[i].setScaleY(on ? 1.08f : 1f);
        }
        geser();
    }

    // Digeser sedikit tiap menit agar layar tidak membekas.
    private void geser() {
        page.setTranslationX(dp(minute % 5 * 4 - 8));
        page.setTranslationY(dp(minute % 3 * 6 - 6));
    }

    /** Nama kartu: 0 imsak, 1-5 lima salat. */
    private String nama(int kartu) {
        return kartu == 0 ? teks.getString(R.string.imsak) : teks.getResources().getStringArray(R.array.salat)[kartu - 1];
    }

    private String momen(java.time.LocalDate hariIni) {
        Hijri.Hitung h = Hijri.terdekat(hariIni, Hijri.saved(this));
        if (h == null) return "";
        String nama = teks.getResources().getStringArray(R.array.momen)[h.momen.ordinal()];
        return h.hari == 0 ? teks.getString(R.string.momen_hari_ini, nama)
                : teks.getResources().getQuantityString(R.plurals.momen_lagi, h.hari, nama, h.hari);
    }

    private boolean ibadah() {
        Mode mode = Mode.saved(this);
        return mode != null && mode.azan();
    }

    private TextView text(LinearLayout parent, int size, int color, int weight) {
        TextView t = new TextView(this);
        t.setTypeface(font);
        t.setFontVariationSettings("'wght' " + weight);
        t.setTextColor(color);
        t.setTextSize(size);
        t.setGravity(Gravity.CENTER);
        t.setIncludeFontPadding(false);
        parent.addView(t, new LinearLayout.LayoutParams(-1, -2));
        return t;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}