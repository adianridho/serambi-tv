#!/usr/bin/env bash
# Lepas Serambi TV dan kembalikan pengaturan awal.  tools/uninstall.sh <ip-tv>
set -uo pipefail
IP="${1:?pakai: uninstall.sh <ip-tv>}"; DIR="$(cd "$(dirname "$0")" && pwd)"; S="$IP:5555"
sh_tv() { adb -s "$S" shell "$@" </dev/null | tr -d '\r'; }
baris() { sed -n "$2p" "$DIR/$1-$IP.txt" 2>/dev/null | tr -d '\r'; }
adb connect "$S" >/dev/null
. "$DIR/berkas.sh"; ambil_catatan
# Menu bawaan dihidupkan dulu agar TV tidak tanpa menu utama.
asal="$(baris beranda 1 | cut -d/ -f1)"
for p in com.google.android.tvlauncher com.google.android.apps.tv.launcherx com.google.android.leanbacklauncher com.mitv.tvhome.atv $asal; do sh_tv pm enable "$p" >/dev/null 2>&1; done
if [ -f "$DIR/nilai-awal-$IP.txt" ]; then
  lama="$(baris nilai-awal 1)"; on="$(baris nilai-awal 2)"
  if [ -z "$lama" ] || [ "$lama" = null ]; then sh_tv settings delete secure enabled_accessibility_services
  else sh_tv settings put secure enabled_accessibility_services "$lama"; fi
  case "$on" in 0|1) sh_tv settings put secure accessibility_enabled "$on" ;; esac
fi
layar="$(baris screensaver 1)"
case "$layar" in ''|null|id.serambitv*) layar=com.google.android.backdrop/.Backdrop ;; esac
sh_tv settings put secure screensaver_components "$layar"
for x in jam:time_12_24 diam:screen_off_timeout; do
  v="$(baris "${x%:*}" 1)"
  if [ "$v" = null ]; then sh_tv settings delete system "${x#*:}"; elif [ -n "$v" ]; then sh_tv settings put system "${x#*:}" "$v"; fi
done
i=1
for k in window_animation_scale transition_animation_scale animator_duration_scale; do
  v="$(baris animasi $i)"; i=$((i+1))
  if [ "$v" = null ]; then sh_tv settings delete global "$k"; elif [ -n "$v" ]; then sh_tv settings put global "$k" "$v"; fi
done
rm -f "$DIR/animasi-$IP.txt" "$DIR/nilai-awal-$IP.txt" "$DIR/screensaver-$IP.txt" "$DIR/jam-$IP.txt" "$DIR/diam-$IP.txt" "$DIR/beranda-$IP.txt"
adb -s "$S" uninstall id.serambi.tvhome
adb -s "$S" uninstall id.serambitv.azan
echo "Selesai. Untuk menghidupkan aplikasi yang didebloat: tools/restore.sh $IP"
