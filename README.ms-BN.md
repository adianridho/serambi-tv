<p><img src="docs/gambar/logo.png" alt="Serambi TV" width="360"></p>

# Serambi TV

[English](README.md) · [Bahasa Indonesia](README.id.md) · [Melayu (Malaysia)](README.ms-MY.md) · [Melayu (Brunei)](README.ms-BN.md) · [Melayu (Singapura)](README.ms-SG.md)

Serambi TV menjadikan Android TV atau Google TV sebagai skrin utama yang tenang dengan azan tepat pada waktunya di Negara Brunei Darussalam. Percuma.

![Skrin utama](docs/gambar/tv/umum-beranda-ms.jpg)
![Penyelamat skrin dengan waktu solat](docs/gambar/tv/muslim-screensaver-id.jpg)
![Mod Masjid](docs/gambar/tv/masjid-layar-id.jpg)

## Paparan

Tangkapan skrin daripada TV sebenar (Xiaomi MiTV-AXSO2, 1920x1080). Skrin Muslim dan Masjid di sini dalam bahasa Indonesia; aplikasi turut ada dalam bahasa Melayu dan Inggeris.

**Pilih mod dan mod Umum** (jam, tarikh, foto latar, tanpa azan)

<p><img src="docs/gambar/tv/pilih-mode-id.jpg" width="49%" alt="Pilih mod"> <img src="docs/gambar/tv/umum-beranda-ms.jpg" width="49%" alt="Skrin utama mod Umum"></p>
<p><img src="docs/gambar/tv/umum-screensaver-ms.jpg" width="49%" alt="Penyelamat skrin mod Umum"> <img src="docs/gambar/tv/umum-pengaturan-id.jpg" width="49%" alt="Tetapan mod Umum"></p>

**Mod Muslim** (waktu solat, azan, peringatan, imsak dan berbuka)

<p><img src="docs/gambar/tv/muslim-screensaver-id.jpg" width="49%" alt="Penyelamat skrin dengan waktu solat"> <img src="docs/gambar/tv/muslim-pengingat-id.jpg" width="49%" alt="Peringatan 3 minit sebelum azan"></p>

**Mod Masjid** (kiraan detik azan dan iqamah, skrin solat, ayat dan hadis)

<p><img src="docs/gambar/tv/masjid-kolom-id.jpg" width="49%" alt="Susun atur lajur, tema gelap"> <img src="docs/gambar/tv/masjid-terang-kolom-id.jpg" width="49%" alt="Susun atur lajur, tema cerah"></p>
<p><img src="docs/gambar/tv/masjid-hitung-mundur-id.jpg" width="49%" alt="Kiraan detik azan"> <img src="docs/gambar/tv/masjid-iqomah-id.jpg" width="49%" alt="Kiraan detik iqamah"></p>
<p><img src="docs/gambar/tv/masjid-salat-id.jpg" width="49%" alt="Skrin solat"> <img src="docs/gambar/tv/masjid-ayat-id.jpg" width="49%" alt="Ayat terbina dalam"></p>

## Ciri-ciri

- **Tiga mod:** Umum (tanpa azan), Muslim dan Masjid
- **Waktu solat rasmi:** KHEU Brunei mengikut daerah; turut menyokong negara jiran (Indonesia, Malaysia, Singapura, Brunei), disimpan untuk kegunaan tanpa internet
- Azan automatik semasa TV dihidupkan, suara bagi setiap waktu solat dengan azan Subuh tersendiri, peringatan, imsak dan berbuka (MUIS tidak menerbitkan waktu imsak)
- **Mod Masjid:** kiraan detik azan dan iqamah, paparan solat dan Jumaat, laporan kewangan dan QR infak, poster pengumuman, ayat dan hadis, kandungan yang berhenti sekitar waktu solat, pemalapan malam, dua susun atur dan tema cerah atau gelap; kandungan diisi dari telefon, susun atur dan tema ditetapkan pada TV
- Alat kawalan jauh melalui pelayar telefon, jika alat kawalan TV hilang
- Nyahkembung (debloat) dengan rancangan dipaparkan dahulu; aplikasi asal hanya dimatikan, tidak dibuang
- **Kembalikan seperti asal** terus dari TV
- Pembetulan waktu solat dan versi baharu ditarik sendiri oleh TV daripada GitHub; aplikasi hanya dikemas kini selepas anda bersetuju (TV meminta sekali kebenaran memasang daripada Serambi TV)
- Paparan dalam bahasa Melayu, Indonesia dan Inggeris

## Pemasangan

Anda perlukan komputer dengan [adb](https://developer.android.com/tools/releases/platform-tools) pada rangkaian yang sama dengan TV. Pada TV: Tetapan > Perihal > tekan *Build* tujuh kali, kemudian hidupkan nyahpepijat USB atau rangkaian dalam Pilihan pembangun.

![](docs/gambar/alur-ms.svg)

**Di Windows, satu klik:** muat turun [Serambi-TV.zip](https://github.com/adianridho/serambi-tv/releases/latest/download/Serambi-TV.zip), ekstrak, kemudian klik dua kali `Pasang-Serambi-TV.bat`. Semuanya automatik: menyediakan adb, mencari TV dan memasang (pemasang dalam bahasa Indonesia). Langkahnya ada dalam `BACA-DULU.txt`.

**Dengan Claude:** buka folder ini dalam Claude Code dan katakan *"Pasang Serambi TV pada TV saya"*.

**Secara manual:**

```
# Windows (PowerShell)
.\tools\install.ps1 -Ip 192.168.1.50 -Beranda
# Mac / Linux
tools/install.sh 192.168.1.50 --beranda
```

Skrip menggunakan APK yang anda bina sendiri (`gradlew assembleRelease`, JDK 17/21 dan Android SDK) atau, setelah keluaran diterbitkan, memuat turun yang terkini. Pilih zon atau bandar pada TV selepas itu.

## Mengembalikan

Pada TV: tetapan Serambi TV > *Kembalikan seperti asal*. Dari komputer: `tools/restore` menghidupkan semula aplikasi yang dimatikan dan `tools/uninstall` membuang Serambi TV.

## Privasi

Aplikasi tidak menghantar apa-apa tentang anda. Pemasang mungkin meminta izin untuk memaklumkan pembuat tentang pemasangan: jenama, model, versi Android, versi aplikasi, negara, dan berjaya atau gagal. Nilainya dipaparkan dahulu dan hanya dihantar jika anda bersetuju.

## Keselamatan

Nyahpepijat membolehkan komputer yang dibenarkan pada rangkaian yang sama mengawal TV. Matikan selepas selesai; alat kawalan web berhenti jika dimatikan. Alat kawalan web tidak disulitkan, gunakan hanya pada rangkaian yang dipercayai.

Diuji pada Xiaomi MiTV-AXSO2 (Android 11): ketiga-tiga mod, azan, kiraan detik iqamah dan pemasangan dari awal; versi awal turut diuji pada Xiaomi MiTV-MOSR4. Pada Panasonic 2KTV-2TH (Android 11): pemasangan, pilihan aplikasi, skrin utama dan azan percubaan dengan bunyi. Jenama TV lain belum diuji.

## Kredit dan lesen

Kod: MIT. Skrin utama lama dan kebanyakan senarai debloat daripada [CleanYourTV](https://github.com/Gathin23/cleanyourtv) (MIT, Gathin); corak pencetus azan daripada [Afnon](https://github.com/egyjs/afnon-android-tv-launcher) (MIT). Fon, bunyi, rakaman azan dan foto mempunyai syarat tersendiri dan **bukan** semuanya MIT: lihat `THIRD_PARTY.md`. Pemilik hak boleh meminta rakaman dipadam: lihat `suara-azan/SUMBER.md`.
