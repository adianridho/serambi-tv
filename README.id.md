<p><img src="docs/gambar/logo.png" alt="Serambi TV" width="360"></p>

# Serambi TV

[English](README.md) · [Bahasa Indonesia](README.id.md) · [Melayu (Malaysia)](README.ms-MY.md) · [Melayu (Brunei)](README.ms-BN.md) · [Melayu (Singapura)](README.ms-SG.md)

Serambi TV mengubah Android TV atau Google TV menjadi beranda yang tenang dengan azan tepat waktu, untuk Indonesia, Malaysia, Singapura, dan Brunei. Gratis.

![Beranda mode Muslim](docs/gambar/tv/muslim-beranda-id.jpg)
![Screensaver dengan jadwal salat](docs/gambar/tv/muslim-screensaver-id.jpg)
![Mode Masjid](docs/gambar/tv/masjid-layar-id.jpg)

## Tampilan

Tangkapan layar dari TV sungguhan (Xiaomi MiTV-AXSO2, 1920x1080). Tampilan Muslim dan Masjid di sini berbahasa Indonesia; aplikasi juga tersedia dalam bahasa Melayu dan Inggris.

**Pilih mode dan mode Umum** (jam, tanggal, foto latar, tanpa azan)

<p><img src="docs/gambar/tv/pilih-mode-id.jpg" width="49%" alt="Pilih mode"> <img src="docs/gambar/tv/umum-beranda-id.jpg" width="49%" alt="Beranda mode Umum"></p>
<p><img src="docs/gambar/tv/umum-screensaver-id.jpg" width="49%" alt="Screensaver mode Umum"> <img src="docs/gambar/tv/umum-pengaturan-id.jpg" width="49%" alt="Pengaturan mode Umum"></p>

**Mode Muslim** (jadwal salat, azan, pengingat, imsak dan berbuka)

<p><img src="docs/gambar/tv/muslim-screensaver-id.jpg" width="49%" alt="Screensaver dengan jadwal"> <img src="docs/gambar/tv/muslim-pengingat-id.jpg" width="49%" alt="Pengingat 3 menit sebelum azan"></p>

**Mode Masjid** (hitung mundur azan dan iqomah, layar salat, ayat dan hadis)

<p><img src="docs/gambar/tv/masjid-kolom-id.jpg" width="49%" alt="Tata letak kolom, tema gelap"> <img src="docs/gambar/tv/masjid-terang-kolom-id.jpg" width="49%" alt="Tata letak kolom, tema terang"></p>
<p><img src="docs/gambar/tv/masjid-hitung-mundur-id.jpg" width="49%" alt="Hitung mundur azan"> <img src="docs/gambar/tv/masjid-iqomah-id.jpg" width="49%" alt="Hitung mundur iqomah"></p>
<p><img src="docs/gambar/tv/masjid-salat-id.jpg" width="49%" alt="Layar saat salat"> <img src="docs/gambar/tv/masjid-ayat-id.jpg" width="49%" alt="Ayat bawaan"></p>

## Fitur

- **Tiga mode:** Umum (tanpa azan), Muslim, dan Masjid
- **Jadwal resmi:** Bimas Islam (Indonesia), JAKIM (Malaysia), MUIS (Singapura), KHEU (Brunei), tersimpan untuk dipakai tanpa internet
- Azan otomatis selama TV hidup, suara per waktu salat dengan azan Subuh tersendiri, pengingat, imsak dan berbuka (MUIS tidak menerbitkan waktu imsak)
- **Mode Masjid:** hitung mundur azan dan iqomah, layar salat dan Jumat, laporan kas dan QR infak, gambar dan video, ayat dan hadis, jadwal konten per rentang waktu, redup layar yang bebas diatur (jam atau waktu salat, hari, dan tingkat gelapnya), dua tata letak dan tema terang atau gelap; semuanya diatur dari HP lewat panel ber-PIN
- Remote lewat browser HP, untuk saat remote TV hilang
- Debloat dengan nama yang mudah dipahami dan saran untuk tiap aplikasi; aplikasi bawaan hanya dimatikan, tidak dihapus (`tools/pilih-aplikasi.ps1` di Windows)
- **Kembalikan seperti semula** langsung dari TV
- Ralat jadwal dan versi baru ditarik sendiri oleh TV dari GitHub; aplikasi baru dipasang hanya setelah Anda setuju (TV meminta sekali izin memasang dari Serambi TV)
- Tampilan bahasa Indonesia, Melayu, dan Inggris

## Pemasangan

Perlu komputer dengan [adb](https://developer.android.com/tools/releases/platform-tools) di jaringan yang sama dengan TV. Di TV: Setelan > Tentang > tekan *Build* tujuh kali, lalu nyalakan USB atau network debugging di Opsi developer.

![](docs/gambar/alur-id.svg)

**Di Windows, satu klik:** unduh [Serambi-TV.zip](https://github.com/adianridho/serambi-tv/releases/latest/download/Serambi-TV.zip), ekstrak, lalu klik dua kali `Pasang-Serambi-TV.bat`. Semuanya otomatis: menyiapkan adb, mencari TV, dan memasang. Langkahnya dijelaskan di `BACA-DULU.txt`.

**Dengan Claude:** buka folder ini di Claude Code lalu katakan *"Pasang Serambi TV di TV saya"*.

**Manual:**

```
# Windows (PowerShell)
.\tools\install.ps1 -Ip 192.168.1.50 -Beranda
# Mac / Linux
tools/install.sh 192.168.1.50 --beranda
```

Skrip memakai APK yang Anda bangun sendiri (`gradlew assembleRelease`, JDK 17/21 dan Android SDK) atau, setelah rilis terbit, mengunduh yang terbaru. Pilih kota di TV sesudahnya.

## Mengembalikan

Di TV: pengaturan Serambi TV > *Kembalikan seperti semula*. Dari komputer: `tools/restore` menghidupkan lagi aplikasi yang didebloat dan `tools/uninstall` melepas Serambi TV.

## Privasi

Aplikasi tidak mengirim apa pun tentang Anda. Pemasang bisa menawarkan memberi tahu pembuat bahwa ada pemasangan: merek, tipe, versi Android, versi aplikasi, negara, dan berhasil atau gagal. Isinya ditampilkan dulu dan hanya dikirim bila Anda setuju.

## Keamanan

Debugging membuat komputer yang diizinkan di jaringan yang sama bisa mengendalikan TV. Matikan setelah selesai; remote web berhenti bila dimatikan. Remote web tidak terenkripsi, pakai hanya di jaringan yang Anda percaya.

Diuji di Xiaomi MiTV-AXSO2 (Android 11): tiga mode, azan, iqomah, dan pemasangan dari awal; versi awal juga diuji di Xiaomi MiTV-MOSR4. Di Panasonic 2KTV-2TH (Android 11): pemasangan, pilihan aplikasi, beranda, dan azan uji bersuara. Merek TV lain belum diuji.

## Kredit dan lisensi

Kode: MIT. Beranda lama dan sebagian besar daftar debloat dari [CleanYourTV](https://github.com/Gathin23/cleanyourtv) (MIT, Gathin); pola pemicu azan dari [Afnon](https://github.com/egyjs/afnon-android-tv-launcher) (MIT). Font, suara, rekaman azan, dan foto punya ketentuan sendiri dan **tidak** semuanya MIT: lihat `THIRD_PARTY.md`. Pemilik hak bisa meminta rekaman dihapus: lihat `suara-azan/SUMBER.md`.
