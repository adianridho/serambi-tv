---
name: serambi-tv
description: Use when someone wants to set up, debloat, calibrate, restore or remove Serambi TV on an Android TV or Google TV over ADB (azan for Indonesia, Malaysia, Singapore and Brunei, mosque mode, home screen, screensaver).
---

# Serambi TV

Pasang dari folder repo Serambi TV. Bicara dalam bahasa pengguna. Skrip `.ps1` untuk Windows, `.sh` untuk Mac/Linux.

## Aturan
- Jangan menyentuh TV sebelum pengguna menyebut IP dan mengatakan boleh.
- Sebelum mengubah apa pun, tampilkan rencana dan tunggu persetujuan.
- Debloat hanya `disable-user`. Jangan `uninstall` paket bawaan. Jangan memakai adb langsung untuk melewati pengaman skrip.
- Paket bertanda TANYA ditanyakan satu per satu.
- Jangan menyimpulkan berhasil tanpa memeriksa hasilnya.

## Langkah
1. **Siapkan.** Perlu `adb` (Android platform-tools). JDK 17/21 dan Android SDK hanya bila membangun APK sendiri. Di TV: Setelan > Preferensi Perangkat > Tentang > tekan "Build" 7 kali, lalu Opsi developer > nyalakan USB debugging (dan Network debugging bila ada). TV dan komputer satu jaringan.
2. **Hubungkan.** `adb connect <ip>:5555`, minta pengguna menyetujui dialog di TV.
3. **Kenali TV.** `adb shell getprop ro.product.manufacturer`, `ro.product.model`, `ro.build.version.sdk`. SDK di bawah 26: aplikasi tidak bisa dipasang; tawarkan debloat saja.
4. **Bangun (opsional).** Bila `alamat.properties` sudah berisi `repo=`, skrip pemasang mengunduh APK rilis terbaru dan langkah ini boleh dilewati. Untuk membangun: pastikan `JAVA_HOME` (JDK 17/21) dan `ANDROID_HOME` (Android SDK) terisi. Windows: `.\gradlew.bat assembleDebug` di akar repo. Mac/Linux: `./gradlew assembleDebug`.
5. **Debloat: pengguna yang memilih.** Cari daftar di `tools/debloat/` atau `tools/debloat/cyt/INDEKS.md` yang cocok dengan model DAN versi Android. Daftar itu hanya bahan pertanyaan, jangan langsung diterapkan. Tidak ada yang cocok: jangan memakai daftar model lain; tunjukkan hasil `pm list packages` dan bahas bersama pengguna.
   - Tanyakan di percakapan, pakai pilihan yang bisa dicentang bila tersedia, satu pertanyaan per kelompok: (a) iklan dan pelacak: matikan atau biarkan (disarankan matikan); (b) aplikasi bawaan pabrik yang mau dimatikan; (c) fitur yang mau dimatikan, misalnya Miracast, Play Games, demo toko; (d) aplikasi tontonan terpasang yang tidak dipakai. Sebut nama yang dikenal pengguna, bukan nama paket. Yang tidak dipilih dibiarkan aktif.
   - Tulis pilihan pengguna ke berkas daftar, satu nama paket per baris. Jalankan `tools/debloat.ps1 -Ip <ip> -Daftar <berkas>` / `tools/debloat.sh` tanpa terapkan untuk melihat rencana, tunjukkan, lalu tunggu persetujuan. Penerapannya lewat pemasang di langkah 6 (`-Daftar <berkas>` / `--daftar <berkas>`, `-Ikut` / `--ikut` untuk paket TANYA yang dipilih), supaya TV menampilkan kemajuannya. Debloat tanpa memasang aplikasi: `debloat` dengan `-Terapkan` / `--terapkan`.
6. **Pasang.** Tanyakan dulu apakah pengguna bersedia memberi tahu pembuat tentang pemasangan ini. Sebutkan isinya persis: merek, tipe, versi Android, versi aplikasi, negara, berhasil/gagal. Lalu `tools/install.ps1 -Ip <ip> -Notif ya|tidak -Negara <Indonesia|Malaysia|Singapura|Brunei>` atau `tools/install.sh <ip> --notif ya|tidak --negara <negara>`. Jangan mengisi `ya` tanpa persetujuan. Selama skrip bekerja TV menampilkan layar "Sedang menyiapkan TV Anda". Skrip juga menyalin rekaman azan dari `suara-azan/` dan menulis catatan pemulihan di TV. Mode Muslim langsung aktif (azan baru berbunyi setelah kota dipilih) dan beranda Serambi tampil saat Home ditekan, tanpa mematikan beranda bawaan. Jangan pakai `-Beranda` / `--beranda` di Google TV: mematikan komponen beranda di sana bisa berujung TV kembali ke pengaturan pabrik. Opsional: jam 24 (`-Jam24` / `--jam24`), screensaver setelah diam (`-LayarDiamMenit 5` / `--diam 5`). Tanyakan juga apakah animasi menu mau dipercepat dua kali (`-Cepat` / `--cepat`); tambahkan hanya bila dijawab ya. Nilai lama disimpan dan dikembalikan saat dilepas.
   Sebelum mengubah apa pun, `debloat` dan `install` menyimpan cadangan di komputer ini: `cadangan/<ip>/`. Beri tahu pengguna letaknya; `BACA-SAYA.txt` di dalamnya berisi cara kembali ke awal.
7. **Periksa.** Tekan Home: beranda Serambi tampil. TV, HDMI, tombol input, dan satu aplikasi streaming masih berfungsi. Mulai ulang TV dan periksa lagi.
8. **Atur.** Mode awal Muslim; minta pengguna memilih kota lewat ajakan di beranda. Di Setelan mode bisa diganti ke Umum atau Masjid, juga bahasa, negara, kota atau zona, dan suara azan. Jadwal dari Bimas Islam, JAKIM, MUIS (tanpa imsak), atau KHEU. Mode Masjid diatur dari HP lewat panel (alamat dan PIN ada di pengaturan TV, Data masjid): informasi masjid, gambar, video MP4, jadwal konten, kas dan QRIS, kota, waktu azan dan iqomah, tema, dan jadwal redup layar. Suara azan tambahan: `tools/suara.ps1 -Ip <ip> -Folder <folder>` atau `tools/suara.sh <ip> <folder>` (azan Subuh di subfolder `Khusus Subuh`). Foto sendiri: `tools/latar.ps1 -Ip <ip> -Folder <folder>` atau `tools/latar.sh <ip> <folder>`, lalu di TV pilih Latar: Album pemilik. Remote HP (opsional): Pengaturan azan > Remote HP, buka `http://<ip>:8787`; tidak terenkripsi, matikan bila tidak dipakai.
9. **Kalibrasi gambar dan suara** (ditawarkan; diubah pengguna lewat menu TV, nama menu berbeda tiap merek). Catat nilai lama dulu.
   - Mode gambar: Film/Movie/Cinema. Suhu warna: Hangat.
   - Penghalus gerakan (MEMC/Motion smoothing): mati. Ketajaman: rendah. Kontras dinamis: mati.
   - Ukuran layar/overscan: penuh (1:1 / Just Scan).
   - Suara: mode Standar; nyalakan penjernih dialog atau volume otomatis bila ada. Uji dengan azan dan acara TV.
10. **Tutup.** Sarankan mematikan Network/USB debugging. Catatan: remote web berhenti bekerja bila debugging dimatikan.

## Mengembalikan
- Dari TV tanpa komputer: pengaturan Serambi TV > Kembalikan seperti semula (debugging harus menyala; TV meminta izin sekali).
- Aplikasi yang didebloat: `tools/restore.ps1 -Ip <ip>` / `tools/restore.sh <ip>`.
- Lepas Serambi TV: `tools/uninstall.ps1 -Ip <ip>` / `tools/uninstall.sh <ip>`.

## Batasan
Katakan terus terang bila ditanya: versi awal diuji di satu TV (Xiaomi MiTV-AXSO2, Android 11); mode Masjid, negara selain Indonesia, pembaruan otomatis, dan pemulihan dari TV baru diuji di emulator.
