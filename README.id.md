<p><img src="docs/gambar/logo.png" alt="Serambi TV" width="360"></p>

# Serambi TV

[English](README.md) · [Bahasa Indonesia](README.id.md) · [Melayu (Malaysia)](README.ms-MY.md) · [Melayu (Brunei)](README.ms-BN.md) · [Melayu (Singapura)](README.ms-SG.md)

Serambi TV mengubah Android TV atau Google TV menjadi beranda yang tenang dengan azan tepat waktu, untuk Indonesia, Malaysia, Singapura, dan Brunei. Gratis.

![Home](docs/gambar/beranda-id.jpg)
![Azan](docs/gambar/saver-id.jpg)
![Mode Masjid](docs/gambar/masjid.jpg)

## Fitur

- **Tiga mode:** Umum (tanpa azan), Muslim, dan Masjid
- **Jadwal resmi:** Bimas Islam (Indonesia), JAKIM (Malaysia), MUIS (Singapura), KHEU (Brunei), tersimpan untuk dipakai tanpa internet
- Azan otomatis selama TV hidup, suara per waktu salat dengan azan Subuh tersendiri, pengingat, imsak dan berbuka (MUIS tidak menerbitkan waktu imsak)
- **Mode Masjid:** hitung mundur azan dan iqomah, layar salat dan Jumat, laporan kas dan QR infak, poster pengumuman, ayat dan hadis, konten yang berhenti di sekitar waktu salat, redup malam, dua tata letak dan tema terang atau gelap; isinya diisi dari HP, tata letak dan tema diatur di TV
- Remote lewat browser HP, untuk saat remote TV hilang
- Debloat dengan rencana ditampilkan dulu; aplikasi bawaan hanya dimatikan, tidak dihapus
- **Kembalikan seperti semula** langsung dari TV
- Ralat jadwal dan versi baru ditarik sendiri oleh TV dari GitHub; aplikasi baru dipasang hanya setelah Anda setuju (TV meminta sekali izin memasang dari Serambi TV)
- Tampilan bahasa Indonesia, Melayu, dan Inggris

## Pemasangan

Perlu komputer dengan [adb](https://developer.android.com/tools/releases/platform-tools) di jaringan yang sama dengan TV. Di TV: Setelan > Tentang > tekan *Build* tujuh kali, lalu nyalakan USB atau network debugging di Opsi developer.

![](docs/gambar/alur-id.svg)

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

Versi awal sudah diuji di Xiaomi MiTV-AXSO2 (Android 11); mode Masjid dan fitur terbaru sejauh ini baru diuji di emulator.

## Kredit dan lisensi

Kode: MIT. Beranda lama dan sebagian besar daftar debloat dari [CleanYourTV](https://github.com/Gathin23/cleanyourtv) (MIT, Gathin); pola pemicu azan dari [Afnon](https://github.com/egyjs/afnon-android-tv-launcher) (MIT). Font, suara, rekaman azan, dan foto punya ketentuan sendiri dan **tidak** semuanya MIT: lihat `THIRD_PARTY.md`. Pemilik hak bisa meminta rekaman dihapus: lihat `suara-azan/SUMBER.md`.
