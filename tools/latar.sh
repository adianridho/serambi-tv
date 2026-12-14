#!/usr/bin/env bash
# Foto latar sendiri.  tools/latar.sh <ip-tv> [folder]   (tanpa folder: kembali ke bawaan)
set -uo pipefail
IP="${1:?pakai: latar.sh <ip-tv> [folder]}"; DIR="${2:-}"; S="$IP:5555"; T=/sdcard/Android/data/id.serambitv.azan/files/latar
[ -z "$DIR" ] || [ -d "$DIR" ] || { echo "folder tidak ada: $DIR" >&2; exit 1; }
adb connect "$S" >/dev/null
adb -s "$S" shell "rm -rf $T; mkdir -p $T" </dev/null
if [ -n "$DIR" ]; then
  for f in "$DIR"/*.[jJ][pP][gG] "$DIR"/*.[jJ][pP][eE][gG] "$DIR"/*.[pP][nN][gG]; do [ -f "$f" ] && adb -s "$S" push "$f" "$T/$(basename "$f")" >/dev/null; done
fi
echo "Foto sendiri di TV:"; adb -s "$S" shell ls "$T" </dev/null
