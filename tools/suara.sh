#!/usr/bin/env bash
# Kirim suara azan sendiri.  tools/suara.sh <ip-tv> <folder-mp3> [nama-subfolder-subuh]
set -uo pipefail
IP="${1:?pakai: suara.sh <ip-tv> <folder> [subfolder-subuh]}"; DIR="${2:?folder belum disebut}"; SUBUH="${3:-Khusus Subuh}"
S="$IP:5555"
. "$(cd "$(dirname "$0")" && pwd)/berkas.sh"
[ -d "$DIR" ] || { echo "folder tidak ada: $DIR" >&2; exit 1; }
adb connect "$S" >/dev/null
[ -n "$(adb -s "$S" shell pm path id.serambitv.azan </dev/null | tr -d '\r')" ] || { echo "Serambi TV belum terpasang di TV. Pasang dulu dengan install.sh." >&2; exit 1; }
for f in "$DIR"/*.[mM][pP]3; do [ ! -f "$f" ] || kirim_berkas "$f" "adzan/$(basename "$f")" || echo "gagal menyalin $(basename "$f")" >&2; done
for f in "$DIR/$SUBUH"/*.[mM][pP]3; do [ ! -f "$f" ] || kirim_berkas "$f" "adzan/subuh/$(basename "$f")" || echo "gagal menyalin $(basename "$f")" >&2; done
echo "Rekaman azan di TV:"; isi_berkas | sed 's/.*letak=//' | grep '^adzan/'
