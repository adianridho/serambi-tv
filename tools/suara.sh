#!/usr/bin/env bash
# Kirim suara azan sendiri.  tools/suara.sh <ip-tv> <folder-mp3> [nama-subfolder-subuh]
set -uo pipefail
IP="${1:?pakai: suara.sh <ip-tv> <folder> [subfolder-subuh]}"; DIR="${2:?folder belum disebut}"; SUBUH="${3:-Khusus Subuh}"
S="$IP:5555"; T=/sdcard/Android/data/id.serambitv.azan/files/adzan
[ -d "$DIR" ] || { echo "folder tidak ada: $DIR" >&2; exit 1; }
adb connect "$S" >/dev/null
[ -n "$(adb -s "$S" shell pm path id.serambitv.azan </dev/null | tr -d '\r')" ] || { echo "Serambi TV belum terpasang di TV. Pasang dulu dengan install.sh." >&2; exit 1; }
adb -s "$S" shell mkdir -p "$T/subuh" </dev/null
for f in "$DIR"/*.[mM][pP]3; do [ -f "$f" ] && adb -s "$S" push "$f" "$T/$(basename "$f")" >/dev/null; done
for f in "$DIR/$SUBUH"/*.[mM][pP]3; do [ -f "$f" ] && adb -s "$S" push "$f" "$T/subuh/$(basename "$f")" >/dev/null; done
echo "Isi folder di TV:"; adb -s "$S" shell ls -R "$T" </dev/null
