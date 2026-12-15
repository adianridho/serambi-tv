package id.serambitv.azan;

/** Perhitungan layar "menyiapkan TV": langkah mana yang sudah, sedang, dan belum, serta kemajuan geraknya. */
final class Persiapan {
    static final int JUMLAH = 4;

    enum Status { SUDAH, KINI, BELUM }

    /** Langkah dari skrip pemasang, 1 sampai JUMLAH; yang terakhir berarti selesai. */
    static int langkah(int minta) {
        return Math.max(1, Math.min(JUMLAH, minta));
    }

    static Status status(int i, int langkah) {
        if (langkah >= JUMLAH || i < langkah - 1) return Status.SUDAH;
        return i == langkah - 1 ? Status.KINI : Status.BELUM;
    }

    /** 0 sebelum jeda, 1 setelah jeda ditambah lama. */
    static float maju(float detik, float jeda, float lama) {
        return Math.max(0f, Math.min(1f, (detik - jeda) / lama));
    }
}
