# Serambi TV

[English](README.md) · [Bahasa Indonesia](README.id.md) · [Melayu (Malaysia)](README.ms-MY.md) · [Melayu (Brunei)](README.ms-BN.md) · [Melayu (Singapura)](README.ms-SG.md)

Serambi TV menjadikan Android TV atau Google TV beranda yang tenang dengan azan tepat waktu.

![](docs/gambar/alur-id.svg)

## Yang sudah berjalan

- Azan otomatis Indonesia mengikuti jadwal resmi Bimas Islam, saat TV menyala
- Suara bisa dipilih per waktu salat, Subuh punya azan sendiri
- Beranda, screensaver jadwal salat, remote web dari HP
- Debloat dengan rencana lebih dulu; aplikasi bawaan hanya dimatikan, tidak dihapus

## Sudah dirancang, belum dibuat

Jadwal resmi Malaysia, Singapura, dan Brunei; mode Umum dan Masjid; tampilan Melayu dan Inggris. Baru diuji di satu TV: Xiaomi MiTV-AXSO2 (Android 11).

## Pasang dengan Claude

Buka folder ini di Claude Code lalu katakan: *"Pasang Serambi TV di TV saya"*. Skill-nya ada di `skills/serambi-tv/SKILL.md`.

## Pasang sendiri

Perlu JDK 17/21, Android SDK (`ANDROID_HOME`), dan `adb`. Di Mac/Linux pakai `./gradlew`. Skrip pasang dan debloat yang baru belum dijalankan di TV asli. Nyalakan USB/network debugging di TV, bangun APK (`gradlew assembleDebug`, lalu `gradlew assembleRelease` di folder `beranda`), kemudian:

```
# Windows (PowerShell)
.\tools\install.ps1 -Ip 192.168.1.50 -Beranda
# Mac / Linux (bash)
tools/install.sh 192.168.1.50 --beranda
```

## Mengembalikan

`tools/restore` menghidupkan lagi aplikasi yang didebloat. `tools/uninstall` melepas Serambi TV dan mengembalikan pengaturan yang disimpan.

## Keamanan

Debugging memungkinkan komputer lain di jaringan yang sama mengendalikan TV setelah diizinkan. Matikan setelah selesai; remote web berhenti bila dimatikan.

## Kredit dan lisensi

MIT. Beranda dan sebagian besar daftar debloat berasal dari [CleanYourTV](https://github.com/Gathin23/cleanyourtv) (MIT, Gathin). Pola pemicu azan dari [Afnon](https://github.com/egyjs/afnon-android-tv-launcher) (MIT). Font, suara, dan foto punya ketentuan sendiri: lihat `THIRD_PARTY.md`.
