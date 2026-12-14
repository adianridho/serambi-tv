# Serambi TV

[English](README.md) · [Bahasa Indonesia](README.id.md) · [Melayu (Malaysia)](README.ms-MY.md) · [Melayu (Brunei)](README.ms-BN.md) · [Melayu (Singapura)](README.ms-SG.md)

Serambi TV menjadikan Android TV atau Google TV skrin utama yang tenang dengan azan tepat pada waktunya.

![](docs/gambar/alur-ms.svg)

## Yang sudah berfungsi

- Azan automatik (buat masa ini hanya mengikut jadual rasmi Indonesia)
- Bunyi boleh dipilih bagi setiap waktu sembahyang, Subuh mempunyai azan tersendiri
- Skrin utama, skrin rehat waktu sembahyang, alat kawalan jauh web dari telefon
- Debloat dengan pelan dipaparkan dahulu; aplikasi asal hanya dinyahaktifkan, tidak dipadam

## Sudah dirancang, belum dibina

Jadual rasmi Kementerian Hal Ehwal Ugama untuk Negara Brunei Darussalam **belum tersedia dalam aplikasi**. Mod Umum dan Masjid serta paparan Bahasa Melayu juga belum dibina. Baru diuji pada satu TV: Xiaomi MiTV-AXSO2 (Android 11).

## Pasang dengan Claude

Buka folder ini dalam Claude Code dan katakan: *"Pasang Serambi TV pada TV saya"*. Skill berada di `skills/serambi-tv/SKILL.md`.

## Pasang sendiri

Memerlukan JDK 17/21, Android SDK (`ANDROID_HOME`) dan `adb`. Pada Mac/Linux gunakan `./gradlew`. Skrip pasang dan debloat yang baharu belum dijalankan pada TV sebenar. Hidupkan USB/network debugging pada TV, bina APK (`gradlew assembleDebug`, kemudian `gradlew assembleRelease` dalam folder `beranda`), lalu:

```
# Windows (PowerShell)
.\tools\install.ps1 -Ip 192.168.1.50 -Beranda
# Mac / Linux (bash)
tools/install.sh 192.168.1.50 --beranda
```

## Pulihkan

`tools/restore` mengaktifkan semula aplikasi yang didebloat. `tools/uninstall` menanggalkan Serambi TV dan memulihkan tetapan yang disimpan.

## Keselamatan

Debugging membolehkan komputer lain dalam rangkaian yang sama mengawal TV selepas dibenarkan. Matikan selepas selesai; alat kawalan web akan berhenti jika dimatikan.

## Kredit dan lesen

MIT. Skrin utama dan kebanyakan senarai debloat daripada [CleanYourTV](https://github.com/Gathin23/cleanyourtv) (MIT, Gathin). Corak pencetus azan daripada [Afnon](https://github.com/egyjs/afnon-android-tv-launcher) (MIT). Fon, bunyi dan foto mempunyai terma sendiri: lihat `THIRD_PARTY.md`.
