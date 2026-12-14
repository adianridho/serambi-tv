#!/usr/bin/env bash
# Foto sendiri ke "Album pemilik".  tools/latar.sh <ip-tv> [folder]   (tanpa folder: hapus foto kiriman komputer)
set -uo pipefail
IP="${1:?pakai: latar.sh <ip-tv> [folder]}"; DIR="${2:-}"; S="$IP:5555"; T=/sdcard/Android/data/id.serambitv.azan/files/album
[ -z "$DIR" ] || [ -d "$DIR" ] || { echo "folder tidak ada: $DIR" >&2; exit 1; }
adb connect "$S" >/dev/null
[ -n "$(adb -s "$S" shell pm path id.serambitv.azan </dev/null | tr -d '\r')" ] || { echo "Serambi TV belum terpasang di TV. Pasang dulu dengan install.sh." >&2; exit 1; }
# Hanya kiriman komputer (pc-*) yang diganti; foto unggahan dari HP dibiarkan.
adb -s "$S" shell "mkdir -p $T; rm -f $T/pc-*" </dev/null
if [ -n "$DIR" ]; then
  for f in "$DIR"/*.[jJ][pP][gG] "$DIR"/*.[jJ][pP][eE][gG] "$DIR"/*.[pP][nN][gG]; do [ -f "$f" ] && adb -s "$S" push "$f" "$T/pc-$(basename "$f")" >/dev/null; done
fi
echo "Isi album di TV:"; adb -s "$S" shell ls "$T" </dev/null
echo "Di TV pilih Latar: Album pemilik."
