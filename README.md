<p><img src="docs/gambar/logo.png" alt="Serambi TV" width="360"></p>

# Serambi TV

[English](README.md) · [Bahasa Indonesia](README.id.md) · [Melayu (Malaysia)](README.ms-MY.md) · [Melayu (Brunei)](README.ms-BN.md) · [Melayu (Singapura)](README.ms-SG.md)

Serambi TV turns an Android TV or Google TV into a calm home screen that plays the azan on time, in Indonesia, Malaysia, Singapore and Brunei. It is free.

![Home](docs/gambar/beranda-en.jpg)
![Azan](docs/gambar/iqomah.jpg)
![Mosque mode](docs/gambar/masjid.jpg)

## What it does

- **Three modes:** General (no azan), Muslim, and Mosque
- **Official schedules:** Bimas Islam (Indonesia), JAKIM (Malaysia), MUIS (Singapore), KHEU (Brunei), saved for offline use
- Automatic azan while the TV is on, a sound per prayer with its own Fajr azan, reminders, imsak and iftar (MUIS publishes no imsak time)
- **Mosque mode:** azan and iqamah countdowns, prayer and Friday screens, cash report and donation QR, posters and announcements, verses and hadith, content that pauses around prayer times, night dimming, two layouts and a light or dark theme; content is entered from a phone, layout and theme on the TV
- Phone web remote, for when the TV remote is lost
- Debloat with the plan shown first; system apps are disabled, never removed
- **Restore** everything from the TV itself
- Schedule corrections and new versions are pulled from GitHub by the TV itself; an app update installs only after you agree (the TV asks once to allow installs from Serambi TV)
- Screens in Indonesian, Malay and English

## Install

You need a computer with [adb](https://developer.android.com/tools/releases/platform-tools) on the same network as the TV. On the TV: Settings > About > press *Build* seven times, then turn on USB or network debugging in Developer options.

![](docs/gambar/alur-en.svg)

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

Tested on a Xiaomi MiTV-AXSO2 (Android 11) with an earlier version; Mosque mode and the newest features have so far been tested on an emulator only.

## Credits and licence

Code: MIT. The old home screen and most debloat lists come from [CleanYourTV](https://github.com/Gathin23/cleanyourtv) (MIT, Gathin); the azan trigger pattern from [Afnon](https://github.com/egyjs/afnon-android-tv-launcher) (MIT). Fonts, sounds, azan recordings and photos have their own terms and are **not** all MIT: see `THIRD_PARTY.md`. Rights holders can ask for removal of a recording: see `suara-azan/SUMBER.md`.
