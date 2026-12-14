package id.serambitv.azan;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.service.dreams.DreamService;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Screensaver: jam besar, tanggal, kota, jadwal hari ini, dan hitung mundur ke salat berikutnya. */
public class JadwalDream extends DreamService {
    private static final String[] NAMES = { "Imsak", "Subuh", "Terbit", "Dhuha", "Dzuhur", "Ashar", "Maghrib", "Isya" };
    /** Kartu untuk lima salat (urutan Schedule.Prayer) dan untuk imsak, terbit, dhuha. */
    private static final int[] PRAYER_CARD = { 1, 4, 5, 6, 7 };
    private static final int[] EXTRA_CARD = { 0, 2, 3 };
    private static final int GREEN = Color.rgb(31, 138, 84);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TextView[] names = new TextView[8];
    private final TextView[] times = new TextView[8];
    private final LinearLayout[] cards = new LinearLayout[8];
    private LinearLayout page;
    private TextView clock, date, countdown;
    private Typeface font;
    private Schedule schedule;
    private int minute = -1;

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
        page.setBackgroundColor(Color.BLACK);
        clock = text(page, 130, Color.WHITE, 400);
        date = text(page, 20, Color.LTGRAY, 300);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(32), 0, 0);
        for (int i = 0; i < 8; i++) {
            cards[i] = new LinearLayout(this);
            cards[i].setOrientation(LinearLayout.VERTICAL);
            cards[i].setPadding(0, dp(14), 0, dp(14));
            names[i] = text(cards[i], 16, Color.LTGRAY, 300);
            names[i].setText(NAMES[i]);
            times[i] = text(cards[i], 30, Color.WHITE, 300);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(104), -2);
            lp.setMargins(dp(4), 0, dp(4), 0);
            row.addView(cards[i], lp);
        }
        page.addView(row);

        countdown = text(page, 30, Color.WHITE, 400);
        countdown.setPadding(0, dp(30), 0, 0);
        countdown.setFontFeatureSettings("tnum");
        setContentView(page);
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
            updateMinute(now);
        }
        Schedule.Next next = schedule.next(now);
        countdown.setText(next == null ? "" : "Menuju " + NAMES[PRAYER_CARD[next.prayer.ordinal()]]
                + "  " + Schedule.hms(Duration.between(now, next.at)));
    }

    private void updateMinute(LocalDateTime now) {
        clock.setText(now.format(DateTimeFormatter.ofPattern("HH:mm")));
        String city = Updater.prefs(this).getString("kabko", "");
        date.setText(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", new Locale("id", "ID")))
                + "  \u00b7  " + (city.isEmpty() ? "Lokasi belum dipilih" : city));

        LocalTime[] today = schedule.times(now.toLocalDate());
        LocalTime[] extra = schedule.extras(now.toLocalDate());
        Schedule.Next next = schedule.next(now);
        for (int i = 0; i < 5; i++) times[PRAYER_CARD[i]].setText(today == null ? "--:--" : today[i].toString());
        for (int i = 0; i < 3; i++) times[EXTRA_CARD[i]].setText(extra == null ? "--:--" : extra[i].toString());

        int spot = next == null ? -1 : PRAYER_CARD[next.prayer.ordinal()];
        // Lewat Isya, yang disorot adalah Subuh besok beserta jamnya.
        if (spot >= 0) times[spot].setText(next.at.toLocalTime().toString());
        for (int i = 0; i < 8; i++) {
            boolean on = i == spot;
            GradientDrawable box = new GradientDrawable();
            box.setColor(on ? GREEN : Color.rgb(30, 30, 30));
            box.setCornerRadius(dp(12));
            cards[i].setBackground(box);
            names[i].setTextColor(on ? Color.WHITE : Color.LTGRAY);
            cards[i].setScaleX(on ? 1.08f : 1f);
            cards[i].setScaleY(on ? 1.08f : 1f);
        }
        // Digeser sedikit tiap menit agar layar tidak membekas.
        page.setTranslationX(dp(minute % 5 * 4 - 8));
        page.setTranslationY(dp(minute % 3 * 6 - 6));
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