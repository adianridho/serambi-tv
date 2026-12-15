#!/usr/bin/env bash
# Tampilkan rencana debloat; baru dijalankan bila diberi --terapkan. Perlu adb dan perl.
#   tools/debloat.sh <ip-tv> <daftar> [--terapkan] [--ikut paket1,paket2]
set -uo pipefail
IP="${1:?pakai: debloat.sh <ip-tv> <daftar> [--terapkan] [--ikut p1,p2]}"; DAFTAR="${2:?daftar belum disebut}"; shift 2
TERAPKAN=; IKUT=
while [ $# -gt 0 ]; do case "$1" in
  --terapkan) TERAPKAN=1 ;; --ikut) IKUT="${2:?}"; shift ;; *) echo "opsi tidak dikenal: $1" >&2; exit 2 ;; esac; shift; done
DIR="$(cd "$(dirname "$0")" && pwd)"
[ -r "$DAFTAR" ] || { echo "tidak bisa membaca: $DAFTAR" >&2; exit 1; }
cocok() { P="$1" perl -ne 'chomp; s/\r$//; next if /^\s*(#|$)/; if ($ENV{P} =~ /$_/) { $ok=1; last } END { exit !$ok }' "$DIR/debloat/$2"; }
ISI="$(tr -d '\r' < "$DAFTAR" | sed 's/#.*//' | awk 'NF && !lihat[$1]++ {print $1}')"
[ -n "$ISI" ] || { echo "daftar kosong: $DAFTAR" >&2; exit 1; }
if printf '%s\n' "$ISI" | grep -qvE '^[A-Za-z_][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$'; then echo "daftar ditolak: ada baris yang bukan nama paket" >&2; exit 1; fi
S="$IP:5555"
adb connect "$S" >/dev/null
ADA="$(adb -s "$S" shell pm list packages -e </dev/null | tr -d '\r' | sed 's/^package://')"
[ "$(printf '%s\n' "$ADA" | wc -l)" -ge 5 ] || { echo "Tidak bisa membaca daftar aplikasi dari TV. Tidak ada yang diubah." >&2; exit 1; }
BERANDA="$(adb -s "$S" shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME </dev/null | tr -d '\r' | tail -n 1 | cut -d/ -f1)"
BAWAAN=' com.google.android.tvlauncher com.google.android.apps.tv.launcherx com.google.android.leanbacklauncher com.mitv.tvhome.atv '
MATIKAN=; N=0
for p in $ISI; do
  if cocok "$p" lindungi.txt; then echo "LINDUNGI $p"
  elif ! printf '%s\n' "$ADA" | grep -qxF "$p"; then echo "LEWATI   $p (tidak ada atau sudah mati)"
  elif [ "$p" = "$BERANDA" ]; then echo "LINDUNGI $p (sedang menjadi menu utama)"
  elif [[ "$BAWAAN" == *" $p "* && "$BERANDA" != id.serambitv.azan && "$BERANDA" != id.serambi.tvhome ]]; then echo "LINDUNGI $p (menu bawaan, beranda Serambi belum aktif)"
  elif cocok "$p" tanya.txt && [[ ",$IKUT," != *",$p,"* ]]; then echo "TANYA    $p (tidak dimatikan tanpa --ikut)"
  else MATIKAN="$MATIKAN $p"; N=$((N+1)); echo "MATIKAN  $p"; fi
done
[ -n "$TERAPKAN" ] || { echo "Rencana saja: $N paket akan dimatikan. Belum ada yang diubah."; exit 0; }
bash "$DIR/cadangan.sh" "$IP" || exit 1
for p in $MATIKAN; do
  hasil="$(adb -s "$S" shell pm disable-user --user 0 "$p" </dev/null 2>&1)"
  if [[ "$hasil" == *disabled* ]]; then echo "$p" >> "$DIR/dimatikan-$IP.txt"; echo "mati    $p"; else echo "GAGAL   $p : $hasil"; fi
done
bash "$DIR/catat.sh" "$IP"
bash "$DIR/cadangan.sh" "$IP"
