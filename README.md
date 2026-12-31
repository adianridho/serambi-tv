<p><img src="docs/gambar/logo.png" alt="Serambi TV" width="360"></p>

# Serambi TV

[English](README.md) · [Bahasa Indonesia](README.id.md) · [Melayu (Malaysia)](README.ms-MY.md) · [Melayu (Brunei)](README.ms-BN.md) · [Melayu (Singapura)](README.ms-SG.md)

Serambi TV turns an Android TV or Google TV into a calm home screen that plays the azan on time, in Indonesia, Malaysia, Singapore and Brunei. It is free.

![Home screen](docs/gambar/tv/umum-beranda-en.jpg)
![Screensaver with prayer times](docs/gambar/tv/muslim-screensaver-id.jpg)
![Mosque mode](docs/gambar/tv/masjid-layar-id.jpg)

## Screenshots

Photos of a real TV (Xiaomi MiTV-AXSO2, 1920x1080). The Muslim and Mosque screens here are in Indonesian; the app also runs in Malay and English.

**Choose a mode, and General mode** (clock, date, background photos, no azan)

<p><img src="docs/gambar/tv/pilih-mode-en.jpg" width="49%" alt="Choose a mode"> <img src="docs/gambar/tv/umum-beranda-en.jpg" width="49%" alt="General mode home screen"></p>
<p><img src="docs/gambar/tv/umum-screensaver-en.jpg" width="49%" alt="General mode screensaver"> <img src="docs/gambar/tv/umum-beranda-ms.jpg" width="49%" alt="General mode in Malay"></p>

**Muslim mode** (prayer times, azan, reminders, imsak and iftar)

<p><img src="docs/gambar/tv/muslim-screensaver-id.jpg" width="49%" alt="Screensaver with prayer times"> <img src="docs/gambar/tv/muslim-pengingat-id.jpg" width="49%" alt="Reminder 3 minutes before the azan"></p>

**Mosque mode** (azan and iqomah countdowns, prayer screen, verses and hadith)

<p><img src="docs/gambar/tv/masjid-kolom-id.jpg" width="49%" alt="Column layout, dark theme"> <img src="docs/gambar/tv/masjid-terang-kolom-id.jpg" width="49%" alt="Column layout, light theme"></p>
<p><img src="docs/gambar/tv/masjid-hitung-mundur-id.jpg" width="49%" alt="Azan countdown"> <img src="docs/gambar/tv/masjid-iqomah-id.jpg" width="49%" alt="Iqomah countdown"></p>
<p><img src="docs/gambar/tv/masjid-salat-id.jpg" width="49%" alt="Prayer screen"> <img src="docs/gambar/tv/masjid-ayat-id.jpg" width="49%" alt="Built-in verse"></p>

## What it does

- **Three modes:** General (no azan), Muslim, and Mosque
- **Official schedules:** Bimas Islam (Indonesia), JAKIM (Malaysia), MUIS (Singapore), KHEU (Brunei), saved for offline use
- Automatic azan while the TV is on, a sound per prayer with its own Fajr azan, reminders, imsak and iftar (MUIS publishes no imsak time)
- **Mosque mode:** azan and iqamah countdowns, prayer and Friday screens, cash report and donation QR, pictures and videos, verses and hadith, content schedules, screen dimming on any schedule (clock or prayer times, days, how dark), two layouts and a light or dark theme; all of it is managed from a phone through a PIN-protected panel
- Phone web remote, for when the TV remote is lost
- Debloat with plain-language names and a recommendation for every app; system apps are disabled, never removed (`tools/pilih-aplikasi.ps1` on Windows)
- **Restore** everything from the TV itself
- Schedule corrections and new versions are pulled from GitHub by the TV itself; an app update installs only after you agree (the TV asks once to allow installs from Serambi TV)
- Screens in Indonesian, Malay and English

## Install

You need a computer with [adb](https://developer.android.com/tools/releases/platform-tools) on the same network as the TV. On the TV: Settings > About > press *Build* seven times, then turn on USB or network debugging in Developer options.

![](docs/gambar/alur-en.svg)

**On Windows, one click:** download [Serambi-TV.zip](https://github.com/adianridho/serambi-tv/releases/latest/download/Serambi-TV.zip), extract it, and double-click `Pasang-Serambi-TV.bat`. It fetches adb, finds the TV, and installs everything (the installer is in Indonesian). `BACA-DULU.txt` inside explains each step.

**With Claude:** open this folder in Claude Code and say *"Set up Serambi TV on my TV"*.

**By hand:**

```
# Windows (PowerShell)
.\tools\install.ps1 -Ip 192.168.1.50 -Beranda
# Mac / Linux
tools/install.sh 192.168.1.50 --beranda
```

The script uses an APK you built (`gradlew assembleRelease`, JDK 17/21 and the Android SDK) or, once releases are published, downloads the latest one. Choose your city on the TV afterwards.

## Undo

On the TV: Serambi TV settings > *Restore the TV*. From the computer: `tools/restore` brings back debloated apps and `tools/uninstall` removes Serambi TV.

## Privacy

The app sends nothing about you. The installer may ask to tell the author about an install: brand, model, Android version, app version, country, and success or failure. It shows the values first and sends only if you say yes.

## Safety

Debugging lets an authorised computer on the same network control the TV. Switch it off when you are done; the web remote stops working if you do. The web remote is not encrypted, so use it only on a network you trust.

Tested on a Xiaomi MiTV-AXSO2 (Android 11): all three modes, the azan, the iqomah countdown and a clean install; an earlier version was also tested on a Xiaomi MiTV-MOSR4. On a Panasonic 2KTV-2TH (Android 11): install, app choices, home screen and a triggered azan with sound. Other TV brands have not been tested.

## Credits and licence

Code: MIT. The old home screen and most debloat lists come from [CleanYourTV](https://github.com/Gathin23/cleanyourtv) (MIT, Gathin); the azan trigger pattern from [Afnon](https://github.com/egyjs/afnon-android-tv-launcher) (MIT). Fonts, sounds, azan recordings and photos have their own terms and are **not** all MIT: see `THIRD_PARTY.md`. Rights holders can ask for removal of a recording: see `suara-azan/SUMBER.md`.
