# Serambi TV Rencana 1: Dasar Bahasa, Mode, dan Pengaturan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Satu aplikasi dengan mode Umum dan Muslim, tampil dalam bahasa Indonesia, Melayu, atau Inggris, dengan pengaturan yang dijalankan remote.

**Architecture:** Keputusan (mode, bahasa, baris pengaturan, momen) berupa Java murni yang dites JUnit. Activity, Dream, dan Service hanya membaca keputusan itu dan teks dari resource Android.

**Tech Stack:** Java 17 source level, Android minSdk 26 / target 34, JUnit 4.13.2, tanpa pustaka baru.

**Spec:** dokumen Project `claude/kekurangan-sebelum-publish.md` (Keputusan pemilik), `claude/rancangan-mode-masjid.md`, dan gambar https://claude.ai/artifact/RA1aGmb6CBSgA7i2s8qBB7 (Pilih Mode, Pengaturan Umum, Pengaturan Muslim).

## Urutan lima rencana
1. **Dasar** (dokumen ini): bahasa, mode, pengaturan.
2. Tampilan Umum dan Muslim: beranda, screensaver, latar slideshow, imsak/berbuka, pengingat.
3. Mode Masjid: layar, hitung mundur, kas/infak, halaman isian HP.
4. Jadwal Malaysia, Singapura, Brunei.
5. Publikasi: berkas azan, tanda tangan rilis, repo GitHub.

## Global Constraints
- Jangan terhubung ke TV. Semua pemeriksaan lewat tes unit dan build di PC.
- Bangun dengan JDK 17 atau 21 (bukan 25). Perintah tes: `.\gradlew.bat testDebugUnitTest`.
- Paket `id.serambitv.azan`; kode di `app/src/main/java/id/serambitv/azan/`, tes di `app/src/test/java/id/serambitv/azan/`.
- Bahasa: `id` (resource bawaan `values/`), `ms` (`values-ms/`), `en` (`values-en/`). Semua negara bisa memilih Inggris.
- Momen mode Muslim hanya enam: Tahun Baru Hijriah, Maulid Nabi, Isra Mikraj, Nuzulul Quran, Idulfitri, Iduladha.
- Hitung mundur Ramadan hilang selama Ramadan dan muncul lagi 1 Syawal.
- Pemasangan v1.0 yang sudah punya kota tetap menjadi mode Muslim dan azannya tetap berbunyi.
- Tidak ada nama pribadi di layar TV.
- Mode Masjid ada di model, tetapi belum ditawarkan di layar sampai Rencana 3.

## Review Focus
- Naik dari v1.0: preferensi `mode` kosong dan `kabko` terisi, azan tidak boleh hilang (Task 1).
- Ganti bahasa selagi layanan azan dan screensaver hidup: teks berikutnya memakai bahasa baru (Task 3).
- Teks Melayu atau Inggris lebih panjang: baris pengaturan tidak terpotong (Task 4, periksa di emulator 960x540 dp).
- Pindah ke Umum lalu kembali ke Muslim: kota dan suara azan tidak hilang (Task 5).
- Nilai tersimpan yang tidak dikenal (mode atau bahasa): tidak crash, pakai bawaan (Task 1, Task 3).

---

### Task 1: Mode aplikasi

**Files:** Create `Mode.java`, `ModeTest.java`. Modify `WatchService.java` (`check`), `JadwalDream.java` (`updateMinute`, `update`).

**Interfaces:**
- Produces: `enum Mode { UMUM, MUSLIM, MASJID; static Mode dari(String simpanan, boolean adaKota); boolean azan(); static Mode saved(Context c) }`. `dari` mengembalikan `null` bila belum pernah memilih. Disimpan di preferensi `azan`, kunci `mode`.

- [ ] **Step 1: Tulis tes yang gagal**

```java
@Test public void naikDariVersiLamaTetapMuslim() { assertEquals(Mode.MUSLIM, Mode.dari("", true)); }
@Test public void pemasanganBaruBelumMemilih() { assertNull(Mode.dari("", false)); }
@Test public void nilaiTakDikenalTidakCrash() { assertEquals(Mode.MUSLIM, Mode.dari("xyz", true)); }
@Test public void hanyaMuslimDanMasjidYangAzan() {
    assertFalse(Mode.UMUM.azan()); assertTrue(Mode.MUSLIM.azan()); assertTrue(Mode.MASJID.azan());
}
```

- [ ] **Step 2: Jalankan tes.** Expected: gagal kompilasi, `Mode` belum ada.
- [ ] **Step 3: Buat `Mode`.** `check()` berhenti bila `mode == null || !mode.azan()`. Screensaver mode Umum menyembunyikan kartu salat, hitung mundur, momen, tanggal Hijriah, dan kota.
- [ ] **Step 4: Jalankan tes.** Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 5: Commit** `feat: mode Umum dan Muslim`.

### Task 2: Momen sebagai data

**Files:** Modify `Hijri.java`, `JadwalDream.java`, `MomenTest.java`.

**Interfaces:**
- Produces: `enum Hijri.Momen { TAHUN_BARU, MAULID, ISRA_MIKRAJ, NUZULUL_QURAN, IDULFITRI, IDULADHA }`; `static final class Hijri.Hitung { final Momen momen; final int hari; }`; `static Hijri.Hitung terdekat(LocalDate today, int koreksi)`; `static int hariKeRamadan(LocalDate today, int koreksi)` (-1 selama Ramadan); `static String label(LocalDate day, int koreksi, String[] bulan)`. `label(day, koreksi)` lama tetap ada. `events` dihapus.

- [ ] **Step 1: Ganti tes momen dengan tes yang gagal**

```java
@Test public void hariIni14Desember() {
    Hijri.Hitung h = Hijri.terdekat(LocalDate.of(2026, 12, 14), 0);
    assertEquals(Hijri.Momen.ISRA_MIKRAJ, h.momen); assertEquals(22, h.hari);
    assertEquals(56, Hijri.hariKeRamadan(LocalDate.of(2026, 12, 14), 0));
}
@Test public void selamaRamadanHitungMundurnyaHilang() {
    assertEquals(-1, Hijri.hariKeRamadan(LocalDate.of(2027, 2, 8), 0));
    assertEquals(Hijri.Momen.NUZULUL_QURAN, Hijri.terdekat(LocalDate.of(2027, 2, 8), 0).momen);
}
@Test public void satuSyawalMunculLagi() {
    assertTrue(Hijri.hariKeRamadan(LocalDate.of(2027, 3, 10), 0) > 300);
    assertEquals(0, Hijri.terdekat(LocalDate.of(2027, 3, 10), 0).hari);
}
```

- [ ] **Step 2: Jalankan tes.** Expected: gagal kompilasi, `terdekat` belum ada.
- [ ] **Step 3: Implementasikan** dan sesuaikan `JadwalDream`: momen di bawah hitung mundur salat, Ramadan di pojok kanan atas.
- [ ] **Step 4: Jalankan tes.** Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 5: Commit** `fix: momen enam hari besar dan hitung mundur Ramadan terpisah`.

### Task 3: Tiga bahasa

**Files:** Create `Bahasa.java`, `BahasaTest.java`, `TeksTest.java`, `res/values/strings.xml`, `res/values-ms/strings.xml`, `res/values-en/strings.xml`. Modify `AdzanActivity.java`, `JadwalDream.java`, `MainActivity.java`, `WatchService.java`, `Volume.java`, `Latar.java`, `HijriProvider.java`, `AndroidManifest.xml` (label layanan).

**Interfaces:**
- Consumes: `Hijri.label(day, koreksi, bulan)`, `Hijri.Momen`.
- Produces: `Bahasa.pilih(String simpanan, String sistem)` mengembalikan `"id"`, `"ms"`, atau `"en"`; `Bahasa.wrap(Context c)` mengembalikan `Context` berbahasa pilihan (lewat `createConfigurationContext`). Kunci preferensi `bahasa`. `Volume.label(Context, int)`, `Latar.label(Context, String)`.

- [ ] **Step 1: Tulis tes yang gagal**

```java
@Test public void pilihanMenang() { assertEquals("en", Bahasa.pilih("en", "in")); }
@Test public void ikutSistem() {
    assertEquals("id", Bahasa.pilih("", "in")); assertEquals("id", Bahasa.pilih("", "id"));
    assertEquals("ms", Bahasa.pilih("", "ms")); assertEquals("en", Bahasa.pilih("", "zh"));
}
@Test public void nilaiTakDikenalIkutSistem() { assertEquals("ms", Bahasa.pilih("xx", "ms")); }
// TeksTest: baca ketiga strings.xml dari src/main/res dengan DocumentBuilderFactory
@Test public void kunciDanPlaceholderSama() {
    assertEquals(kunci("values"), kunci("values-ms"));
    assertEquals(kunci("values"), kunci("values-en"));
}
```
`kunci(dir)` mengembalikan `Map<String, List<String>>`: nama ke daftar placeholder `%…` terurut, termasuk tiap butir `string-array`.

- [ ] **Step 2: Jalankan tes.** Expected: gagal.
- [ ] **Step 3: Pindahkan semua teks layar ke resource.** Activity memakai `attachBaseContext(Bahasa.wrap(base))`; Dream dan Service mengambil teks lewat `Bahasa.wrap(this)` tiap kali menggambar, agar ganti bahasa langsung berlaku. Nama bulan Melayu: Muharam, Safar, Rabiulawal, Rabiulakhir, Jamadilawal, Jamadilakhir, Rejab, Syaaban, Ramadan, Syawal, Zulkaedah, Zulhijah. Inggris: Muharram, Safar, Rabi al-Awwal, Rabi al-Thani, Jumada al-Awwal, Jumada al-Thani, Rajab, Sha'ban, Ramadan, Shawwal, Dhu al-Qadah, Dhu al-Hijjah. Subuh/Dzuhur/Ashar/Maghrib/Isya: Melayu `Subuh, Zohor, Asar, Maghrib, Isyak`; Inggris `Fajr, Dhuhr, Asr, Maghrib, Isha`.
- [ ] **Step 4: Jalankan tes dan `.\gradlew.bat assembleDebug`.** Expected: `BUILD SUCCESSFUL`. Lalu `Select-String -Path app\src\main\java\id\serambitv\azan\MainActivity.java,app\src\main\java\id\serambitv\azan\AdzanActivity.java,app\src\main\java\id\serambitv\azan\JadwalDream.java -Pattern 'Waktu |Menuju |Lokasi|Simpan|Batal'` Expected: tidak ada hasil berupa teks layar.
- [ ] **Step 5: Commit** `feat: bahasa Indonesia, Melayu, Inggris`.

### Task 4: Pengaturan dengan remote

**Files:** Create `Baris.java`, `BarisTest.java`. Modify `MainActivity.java`.

**Interfaces:**
- Consumes: `Mode.saved`, `Bahasa.wrap`.
- Produces: `enum Baris { MODE, BAHASA, LOKASI, AZAN_SUBUH, AZAN_DZUHUR, AZAN_ASHAR, AZAN_MAGHRIB, AZAN_ISYA, VOLUME, HIJRIAH, LATAR, REMOTE; static List<Baris> untuk(Mode m); static int geser(int posisi, int arah, int jumlah) }`.

- [ ] **Step 1: Tulis tes yang gagal**

```java
@Test public void umumTanpaBarisIbadah() {
    assertEquals(Arrays.asList(Baris.MODE, Baris.BAHASA, Baris.LATAR, Baris.REMOTE), Baris.untuk(Mode.UMUM));
}
@Test public void muslimLengkap() { assertEquals(12, Baris.untuk(Mode.MUSLIM).size()); }
@Test public void geserMelingkar() { assertEquals(3, Baris.geser(0, -1, 4)); assertEquals(0, Baris.geser(3, 1, 4)); }
```

- [ ] **Step 2: Jalankan tes.** Expected: gagal kompilasi.
- [ ] **Step 3: Gambar ulang layar pengaturan** sesuai gambar: baris label di kiri, `◀ nilai ▶` di kanan; kiri/kanan mengubah nilai, OK pada Lokasi dan Remote membuka dialog yang sudah ada. Peringatan layanan azan mati tetap tampil pada mode Muslim. Contoh bunyi diputar saat suara azan diganti dan berhenti saat baris ditinggalkan.
- [ ] **Step 4: Jalankan tes dan `assembleDebug`.** Expected: `BUILD SUCCESSFUL`. Buka di emulator Android TV dalam tiga bahasa: tidak ada teks terpotong. Tanpa emulator, catat sebagai belum diuji.
- [ ] **Step 5: Commit** `feat: pengaturan per mode dengan remote`.

### Task 5: Layar Pilih Mode

**Files:** Create `PilihModeActivity.java`. Modify `MainActivity.java`, `AndroidManifest.xml`, `ModeTest.java`.

**Interfaces:**
- Consumes: `Mode.saved`, `Mode.dari`.
- Produces: `static List<Mode> Mode.ditawarkan()` mengembalikan `[UMUM, MUSLIM]` (MASJID ditambahkan di Rencana 3).

- [ ] **Step 1: Tulis tes yang gagal:** `assertEquals(Arrays.asList(Mode.UMUM, Mode.MUSLIM), Mode.ditawarkan());`
- [ ] **Step 2: Jalankan tes.** Expected: gagal kompilasi.
- [ ] **Step 3: Buat layarnya** sesuai gambar Pilih Mode (dua kartu dari `ditawarkan()`). `MainActivity` membukanya bila `Mode.saved == null`; baris MODE juga membukanya. Memilih mode hanya menulis kunci `mode`; preferensi lain tidak disentuh.
- [ ] **Step 4: Jalankan semua tes dan `assembleDebug`.** Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 5: Commit** `feat: layar pilih mode`.

## Di luar rencana ini
Teks halaman remote HP (`assets/remote.html`) diterjemahkan di Rencana 3, bersama halaman isian masjid. Beranda (`beranda/`) mengikuti mode dan bahasa di Rencana 2.
