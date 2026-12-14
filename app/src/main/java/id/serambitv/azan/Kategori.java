package id.serambitv.azan;

/** Ubin beranda dan aplikasi yang termasuk di dalamnya. */
enum Kategori {
    VIDEO("youtube.tv|youtube.tvkids|tiktok|bstar|twitch"),
    FILM("netflix|amazon.amazonvideo|disney|hotstar|viu|vidio|iqiyi|wetv|hbo|catchplay|primevideo"),
    SIARAN("livetv|com.google.android.tv$|mitv.livetv|dvb|tvplayer|rctiplus|mivo|useeTV|visionplus"),
    MUSIK("spotify|youtube.tvmusic|joox|deezer|resso"),
    APLIKASI(".");

    private final java.util.regex.Pattern pola;

    Kategori(String pola) {
        this.pola = java.util.regex.Pattern.compile(pola, java.util.regex.Pattern.CASE_INSENSITIVE);
    }

    boolean memuat(String paket) {
        return pola.matcher(paket).find();
    }

    /** Sapaan: 0 pagi, 1 siang, 2 sore, 3 malam. */
    static int waktu(int jam) {
        return jam >= 4 && jam < 11 ? 0 : jam >= 11 && jam < 15 ? 1 : jam >= 15 && jam < 18 ? 2 : 3;
    }
}
