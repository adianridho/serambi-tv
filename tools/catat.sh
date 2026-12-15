#!/usr/bin/env bash
# Tulis catatan perubahan ke TV, agar "Kembalikan seperti semula" di TV bisa dipakai tanpa komputer.
#   tools/catat.sh <ip-tv>
set -uo pipefail
IP="${1:?pakai: catat.sh <ip-tv>}"
DIR="$(cd "$(dirname "$0")" && pwd)"; S="$IP:5555"
# Tanpa aplikasi, folder buatan adb kelak tidak bisa dibaca aplikasi.
[ -n "$(adb -s "$S" shell pm path id.serambitv.azan </dev/null | tr -d '\r')" ] || exit 0
isi() { [ -f "$DIR/$1-$IP.txt" ] && tr -d '\r' < "$DIR/$1-$IP.txt" | awk 'NF'; }
TMP="$(mktemp)"
{
  isi dimatikan | sed 's/^/paket /'
  isi beranda | sed 's/^/beranda /'
  for x in "screensaver secure screensaver_components" "jam system time_12_24" "diam system screen_off_timeout"; do
    set -- $x; [ -f "$DIR/$1-$IP.txt" ] || continue
    # Kosong berarti setelannya memang belum pernah diisi.
    v="$(isi "$1")"; case "$v" in id.serambitv*) continue ;; esac; echo "atur $2 $3 ${v:-null}"
  done
  i=1
  for k in window_animation_scale transition_animation_scale animator_duration_scale; do
    v="$(isi animasi | sed -n ${i}p)"; i=$((i+1)); [ -z "$v" ] || echo "atur global $k $v"
  done
  # Aksesibilitas paling akhir: mengembalikannya mematikan layanan azan.
  lama="$(isi nilai-awal | sed -n 1p)"; on="$(isi nilai-awal | sed -n 2p)"
  [ -z "$on" ] || { echo "atur secure enabled_accessibility_services $lama"; echo "atur secure accessibility_enabled $on"; }
} > "$TMP"
D=/sdcard/Android/data/id.serambitv.azan/files
adb -s "$S" shell mkdir -p "$D" </dev/null >/dev/null
adb -s "$S" push "$TMP" "$D/pulihkan.txt" >/dev/null 2>&1 || echo "Catatan pemulihan tidak bisa ditulis ke TV. Pemulihan tetap bisa dari komputer ini." >&2
rm -f "$TMP"
