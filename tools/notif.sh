#!/usr/bin/env bash
# Notif pemasangan ke pembuat Serambi TV, hanya bila disetujui. Enam data saja.
#   tools/notif.sh <ip-tv> [berhasil|gagal] [negara] [ya|tidak]
set -uo pipefail
IP="${1:?pakai: notif.sh <ip-tv> [berhasil|gagal] [negara] [ya|tidak]}"; STATUS="${2:-berhasil}"; NEGARA="${3:-}"; NOTIF="${4:-}"
DIR="$(cd "$(dirname "$0")" && pwd)"; S="$IP:5555"
URL="$(sed -n 's/^notif=//p' "$DIR/../alamat.properties" 2>/dev/null | tr -d '\r')"
[ -n "$URL" ] && [ "$NOTIF" != tidak ] || exit 0
[ "$NOTIF" = ya ] || [ -t 0 ] || exit 0
# Huruf yang diterima penampung saja; selebihnya dibuang.
rapi() { local r; r="$(printf '%s' "$1" | tr -cd 'A-Za-z0-9 ._()/-' | sed 's/^[^A-Za-z0-9]*//' | cut -c1-40)"; printf '%s' "${r:-tidak diketahui}"; }
prop() { rapi "$(adb -s "$S" shell getprop "$1" </dev/null)"; }
if [ -z "$NEGARA" ] && [ "$NOTIF" != ya ]; then
  read -r -p "Negara: 1) Indonesia 2) Malaysia 3) Singapura 4) Brunei 5) Lainnya: " n
  case "$n" in 1) NEGARA=Indonesia ;; 2) NEGARA=Malaysia ;; 3) NEGARA=Singapura ;; 4) NEGARA=Brunei ;; esac
fi
case "$NEGARA" in Indonesia|Malaysia|Singapura|Brunei) ;; *) NEGARA=Lainnya ;; esac
VERSI="$(adb -s "$S" shell dumpsys package id.serambitv.azan </dev/null | tr -d '\r' | sed -n 's/.*versionName=//p' | head -n 1)"
if [ -n "$VERSI" ]; then VERSI="$(rapi "$VERSI")"; else VERSI=belum; fi
JSON="{\"merek\":\"$(prop ro.product.manufacturer)\",\"tipe\":\"$(prop ro.product.model)\",\"android\":\"$(prop ro.build.version.release)\",\"aplikasi\":\"$VERSI\",\"negara\":\"$NEGARA\",\"status\":\"$STATUS\"}"
if [ "$NOTIF" != ya ]; then
  echo "Data yang dikirim ke pembuat Serambi TV (hanya ini): $JSON"
  read -r -p "Kirim? (y/t): " j; [ "$j" = y ] || exit 0
fi
curl -sS -L --max-time 15 -H 'Content-Type: application/json' -d "$JSON" "$URL" >/dev/null && echo "Notif terkirim." || echo "Notif tidak terkirim (tidak mengganggu pemasangan)."
