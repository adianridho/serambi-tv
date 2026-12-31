#!/usr/bin/env bash
# Hidupkan lagi semua yang dimatikan debloat.  tools/restore.sh <ip-tv>
set -uo pipefail
IP="${1:?pakai: restore.sh <ip-tv>}"; S="$IP:5555"
DIR="$(cd "$(dirname "$0")" && pwd)"
CATATAN="$DIR/dimatikan-$IP.txt"
adb connect "$S" >/dev/null
. "$DIR/berkas.sh"; ambil_catatan
[ -f "$CATATAN" ] || { echo "Tidak ada yang perlu dikembalikan."; exit 0; }
SISA=
for p in $(tr -d '\r' < "$CATATAN"); do
  hasil="$(adb -s "$S" shell pm enable "$p" </dev/null 2>&1)"
  if [[ "$hasil" == *enabled* ]]; then echo "hidup   $p"; else SISA="$SISA $p"; echo "GAGAL   $p : $hasil"; fi
done
if [ -n "$SISA" ]; then printf '%s\n' $SISA > "$CATATAN"; else rm "$CATATAN"; fi
bash "$DIR/catat.sh" "$IP"
