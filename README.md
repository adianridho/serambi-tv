# Serambi TV

[English](README.md) · [Bahasa Indonesia](README.id.md) · [Melayu (Malaysia)](README.ms-MY.md) · [Melayu (Brunei)](README.ms-BN.md) · [Melayu (Singapura)](README.ms-SG.md)

Serambi TV turns an Android TV or Google TV into a calm home screen that plays the azan on time.

![](docs/gambar/alur-en.svg)

## What works today

- Automatic azan for Indonesia, following the official Bimas Islam schedule, while the TV is on
- A selectable sound per prayer, with its own Fajr azan
- Home screen, prayer screensaver, phone web remote
- Debloat with a plan shown first; system packages are only disabled, never removed

## Designed, not built yet

Official schedules for Malaysia, Singapore and Brunei; General and Mosque modes; Malay and English screens. Tested on one TV only: Xiaomi MiTV-AXSO2 (Android 11).

## Install with Claude

Open this folder in Claude Code and say: *"Set up Serambi TV on my TV"*. The skill is in `skills/serambi-tv/SKILL.md`.

## Install by hand

Needs JDK 17/21, the Android SDK (`ANDROID_HOME`) and `adb`. On Mac/Linux use `./gradlew`. The new install and debloat scripts have not been run on a real TV yet. Turn on USB/network debugging on the TV, build the APKs (`gradlew assembleDebug`, then `gradlew assembleRelease` inside `beranda`), then:

```
# Windows (PowerShell)
.\tools\install.ps1 -Ip 192.168.1.50 -Beranda
# Mac / Linux (bash)
tools/install.sh 192.168.1.50 --beranda
```

## Undo

`tools/restore` brings back debloated apps. `tools/uninstall` removes Serambi TV and restores saved settings.

## Safety

Debugging lets any computer on the same network control the TV once authorised. Switch it off when you are done; the web remote stops working if you do.

## Credits and licence

MIT. The home screen and most debloat lists come from [CleanYourTV](https://github.com/Gathin23/cleanyourtv) (MIT, Gathin). The azan trigger pattern comes from [Afnon](https://github.com/egyjs/afnon-android-tv-launcher) (MIT). Fonts, sounds and photos have their own terms: see `THIRD_PARTY.md`.
