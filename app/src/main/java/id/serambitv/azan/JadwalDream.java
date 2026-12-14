package id.serambitv.azan;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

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
    private final List<String> photos = new ArrayList<>();
    private File ownPhotos;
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
            cards[i].setPadding(0, dp(14), 0, dp(14));
            names[i] = text(cards[i], 16, Color.LTGRAY, 300);
            times[i] = text(cards[i], 30, Color.WHITE, 300);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(132), -2);
            lp.setMargins(dp(4), 0, dp(4), 0);
            row.addView(cards[i], lp);
        }
        page.addView(row);

        countdown = text(page, 30, Color.WHITE, 400);
        countdown.setPadding(0, dp(30), 0, 0);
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
                showPhoto(System.currentTimeMillis() / 60000);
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
        setContentView(root);
        findPhotos();
    }

    /** Foto sendiri di Android/data/id.serambitv.azan/files/latar menggantikan foto bawaan di assets/latar. */
    private void findPhotos() {
        photos.clear();
        ownPhotos = null;
        File folder = new File(getExternalFilesDir(null), "latar");
        String[] names = folder.list((d, n) -> n.toLowerCase(Locale.ROOT).matches(".*\\.(jpe?g|png)"));
        if (names != null && names.length > 0) {
            ownPhotos = folder;
        } else {
            try {
                names = getAssets().list("latar");
            } catch (IOException e) {
                names = null;
            }
        }
        if (names == null) return;
        Arrays.sort(names);
        photos.addAll(Arrays.asList(names));
    }

    private void showPhoto(long index) {
        if (photos.isEmpty()) return;
        String name = photos.get((int) (index % photos.size()));
        try (InputStream in = ownPhotos != null ? new FileInputStream(new File(ownPhotos, name)) : getAssets().open("latar/" + name)) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            // Foto besar milik sendiri diperkecil agar memori TV cukup.
            if (ownPhotos != null) o.inSampleSize = sample(new File(ownPhotos, name));
            background.setImageBitmap(BitmapFactory.decodeStream(in, null, o));
        } catch (IOException | OutOfMemoryError e) {
            background.setImageDrawable(null);
        }
    }

    private static int sample(File f) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getPath(), o);
        int s = 1;
        while (o.outWidth / (s * 2) >= 1920 || o.outHeight / (s * 2) >= 1920) s *= 2;
        return s;
    }

    @Override public void onDreamingStarted() {
        minute = -1;
        handler.post(tick);
    }

    @Override public void onDreamingStopped() {
        handler.removeCallbacks(tick);
    }

    private void update() {
        LocalDateTime now = LocalDateTime.now(Kemenag.zone(Updater.prefs(this).getString("prov", "")));
        if (now.getMinute() != minute) {
            minute = now.getMinute();
            schedule = Schedule.parse(Updater.read(this));
            teks = Bahasa.wrap(this);
            updateMinute(now);
            if (video == null) showPhoto(System.currentTimeMillis() / 60000);
        }
        Schedule.Next next = ibadah() ? schedule.next(now) : null;
        if (next == null) {
            countdown.setText("");
            return;
        }
        String target = nama(PRAYER_CARD[next.prayer.ordinal()]);
        LocalDateTime at = next.at;
        // Saat Ramadan: hitung mundur ke imsak sebelum subuh, dan "berbuka" menjelang maghrib.
        if (Hijri.isRamadan(at.toLocalDate(), Hijri.saved(this))) {
            LocalTime[] extra = schedule.extras(at.toLocalDate());
            if (next.prayer == Schedule.Prayer.SUBUH && extra != null && now.isBefore(at.toLocalDate().atTime(extra[0]))) {
                target = nama(0);
                at = at.toLocalDate().atTime(extra[0]);
            } else if (next.prayer == Schedule.Prayer.MAGHRIB) {
                target = teks.getString(R.string.berbuka);
            }
        }
        countdown.setText(teks.getString(R.string.menuju, target, Schedule.hms(Duration.between(now, at))));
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
        if (!ibadah) {
            date.setText(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Bahasa.locale(this))));
            geser();
            return;
        }
        String city = Updater.prefs(this).getString("kabko", "");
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

        int spot = next == null ? -1 : PRAYER_CARD[next.prayer.ordinal()];
        // Lewat Isya, yang disorot adalah Subuh besok beserta jamnya.
        if (spot >= 0) times[spot].setText(next.at.toLocalTime().toString());
        for (int i = 0; i < 6; i++) {
            boolean on = i == spot;
            GradientDrawable box = new GradientDrawable();
            box.setColor(on ? GREEN : Color.argb(170, 20, 20, 20));
            box.setCornerRadius(dp(12));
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