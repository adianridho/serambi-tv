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

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Screensaver: jam besar, tanggal, kota, dan jadwal salat hari ini. */
public class JadwalDream extends DreamService {
    private static final String[] NAMES = { "Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya" };
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TextView[] times = new TextView[5];
    private final LinearLayout[] cards = new LinearLayout[5];
    private LinearLayout page;
    private TextView clock, date;
    private Typeface font;
    private int minute = -1;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            update();
            handler.postDelayed(this, 1000);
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
        clock = text(page, 130, Color.WHITE);
        date = text(page, 18, Color.LTGRAY);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(32), 0, 0);
        for (int i = 0; i < 5; i++) {
            cards[i] = new LinearLayout(this);
            cards[i].setOrientation(LinearLayout.VERTICAL);
            cards[i].setPadding(0, dp(14), 0, dp(14));
            text(cards[i], 18, Color.LTGRAY).setText(NAMES[i]);
            times[i] = text(cards[i], 36, Color.WHITE);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(150), -2);
            lp.setMargins(dp(6), 0, dp(6), 0);
            row.addView(cards[i], lp);
        }
        page.addView(row);
        setContentView(page);
    }

    @Override public void onDreamingStarted() {
        handler.post(tick);
    }

    @Override public void onDreamingStopped() {
        handler.removeCallbacks(tick);
    }

    private void update() {
        LocalDateTime now = LocalDateTime.now(Kemenag.zone(Updater.prefs(this).getString("prov", "")));
        if (now.getMinute() == minute) return;
        minute = now.getMinute();
        clock.setText(now.format(DateTimeFormatter.ofPattern("HH:mm")));
        String city = Updater.prefs(this).getString("kabko", "");
        date.setText(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", new Locale("id", "ID")))
                + (city.isEmpty() ? "  ·  Lokasi belum dipilih" : "  ·  " + city));
        Schedule schedule = Schedule.parse(Updater.read(this));
        LocalTime[] today = schedule.times(now.toLocalDate());
        Schedule.Next next = schedule.next(now);
        for (int i = 0; i < 5; i++) {
            times[i].setText(today == null ? "--:--" : today[i].toString());
            GradientDrawable box = new GradientDrawable();
            box.setColor(Color.rgb(30, 30, 30));
            box.setCornerRadius(dp(12));
            if (next != null && next.prayer.ordinal() == i) box.setStroke(dp(2), Color.rgb(45, 180, 110));
            cards[i].setBackground(box);
        }
        // Digeser sedikit tiap menit agar layar tidak membekas.
        page.setTranslationX(dp(minute % 5 * 4 - 8));
        page.setTranslationY(dp(minute % 3 * 6 - 6));
    }

    private TextView text(LinearLayout parent, int size, int color) {
        TextView t = new TextView(this);
        t.setTypeface(font);
        t.setFontVariationSettings("'wght' 200");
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
