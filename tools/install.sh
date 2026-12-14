#!/usr/bin/env bash
# Pasang Serambi TV (Mac/Linux).  tools/install.sh <ip-tv> [--beranda] [--jam24] [--diam MENIT]
set -uo pipefail
IP="${1:?pakai: install.sh <ip-tv> [--beranda] [--jam24] [--diam MENIT]}"; shift
BERANDA=; JAM24=; DIAM=
while [ $# -gt 0 ]; do case "$1" in
  --beranda) BERANDA=1 ;; --jam24) JAM24=1 ;; --diam) DIAM="${2:?}"; shift ;; *) echo "opsi tidak dikenal: $1" >&2; exit 2 ;; esac; shift; done
DIR="$(cd "$(dirname "$0")" && pwd)"; S="$IP:5555"
APK="${APK:-$DIR/../app/build/outputs/apk/debug/app-debug.apk}"
BAPK="${BERANDA_APK:-$DIR/../beranda/app/build/outputs/apk/release/app-release.apk}"
SVC=id.serambitv.azan/id.serambitv.azan.WatchService
sh_tv() { adb -s "$S" shell "$@" </dev/null | tr -d '\r'; }
simpan() { local f="$DIR/$1-$IP.txt"; shift; [ -f "$f" ] || printf '%s\n' "$@" > "$f"; }
adb connect "$S" >/dev/null
adb -s "$S" install -r "$APK" || { echo "Pemasangan gagal" >&2; exit 1; }
lama="$(sh_tv settings get secure enabled_accessibility_services)"
simpan nilai-awal "$lama" "$(sh_tv settings get secure accessibility_enabled)"
daftar="$( { printf '%s\n' "$lama" | tr ':' '\n' | grep -vxF -e null -e "$SVC" -e ''; echo "$SVC"; } | paste -sd: - )"
sh_tv settings put secure enabled_accessibility_services "$daftar"
sh_tv settings put secure accessibility_enabled 1
simpan screensaver "$(sh_tv settings get secure screensaver_components)"
sh_tv settings put secure screensaver_components id.serambitv.azan/.JadwalDream
[ -z "$JAM24" ] || { simpan jam "$(sh_tv settings get system time_12_24)"; sh_tv settings put system time_12_24 24; }
[ -z "$DIAM" ] || { simpan diam "$(sh_tv settings get system screen_off_timeout)"; sh_tv settings put system screen_off_timeout $((DIAM*60000)); }
if [ -n "$BERANDA" ]; then
  adb -s "$S" install -r "$BAPK" || { echo "Pemasangan beranda gagal; menu bawaan tidak diubah" >&2; exit 1; }
  menu() { sh_tv cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -n 1 | cut -d/ -f1; }
  sh_tv cmd package set-home-activity id.serambi.tvhome/com.gathin.tvhome.MainActivity >/dev/null
  kini="$(menu)"
  case "$kini" in com.google.android.tvlauncher|com.google.android.apps.tv.launcherx|com.google.android.leanbacklauncher)
    sh_tv pm disable-user --user 0 "$kini" >/dev/null
    if [ "$(menu)" = id.serambi.tvhome ]; then echo "$kini" >> "$DIR/dimatikan-$IP.txt"; else sh_tv pm enable "$kini" >/dev/null; fi ;;
  esac
  if [ "$(menu)" = id.serambi.tvhome ]; then echo "Beranda Serambi aktif."; else echo "Beranda belum menjadi menu utama. Menu bawaan dibiarkan hidup." >&2; fi
fi
echo "Serambi TV terpasang."
