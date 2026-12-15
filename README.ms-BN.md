<p><img src="docs/gambar/logo.png" alt="Serambi TV" width="360"></p>

# Serambi TV

[English](README.md) · [Bahasa Indonesia](README.id.md) · [Melayu (Malaysia)](README.ms-MY.md) · [Melayu (Brunei)](README.ms-BN.md) · [Melayu (Singapura)](README.ms-SG.md)

Serambi TV menjadikan Android TV atau Google TV sebagai skrin utama yang tenang dengan azan tepat pada waktunya di Negara Brunei Darussalam. Percuma.

![Home](docs/gambar/beranda-ms.jpg)
![Azan](docs/gambar/saver-ms.jpg)
![Mod Masjid](docs/gambar/masjid.jpg)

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

Versi awal telah diuji pada Xiaomi MiTV-AXSO2 (Android 11); mod Masjid dan ciri terbaharu setakat ini hanya diuji pada emulator.

## Kredit dan lesen

Kod: MIT. Skrin utama lama dan kebanyakan senarai debloat daripada [CleanYourTV](https://github.com/Gathin23/cleanyourtv) (MIT, Gathin); corak pencetus azan daripada [Afnon](https://github.com/egyjs/afnon-android-tv-launcher) (MIT). Fon, bunyi, rakaman azan dan foto mempunyai syarat tersendiri dan **bukan** semuanya MIT: lihat `THIRD_PARTY.md`. Pemilik hak boleh meminta rakaman dipadam: lihat `suara-azan/SUMBER.md`.
