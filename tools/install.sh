#!/usr/bin/env bash
# Pasang Serambi TV (Mac/Linux).  tools/install.sh <ip-tv> [--beranda] [--jam24] [--cepat] [--diam MENIT]
#   --cepat: animasi menu dua kali lebih cepat.
#   [--daftar <berkas> [--ikut p1,p2]]  debloat sesudah aplikasi terpasang, TV menampilkan kemajuannya.
#   [--notif ya|tidak] [--negara Indonesia]  notif pemasangan ke pembuat (tanpa --notif ditanyakan)
set -uo pipefail
IP="${1:?pakai: install.sh <ip-tv> [--beranda] [--jam24] [--diam MENIT]}"; shift
BERANDA=; JAM24=; CEPAT=; DIAM=; NOTIF=; NEGARA=; DAFTAR=; IKUT=
while [ $# -gt 0 ]; do case "$1" in
  --beranda) BERANDA=1 ;; --jam24) JAM24=1 ;; --cepat) CEPAT=1 ;; --diam) DIAM="${2:?}"; shift ;; --notif) NOTIF="${2:?}"; shift ;; --negara) NEGARA="${2:?}"; shift ;; --daftar) DAFTAR="${2:?}"; shift ;; --ikut) IKUT="${2:?}"; shift ;; *) echo "opsi tidak dikenal: $1" >&2; exit 2 ;; esac; shift; done
DIR="$(cd "$(dirname "$0")" && pwd)"; S="$IP:5555"
[ -z "$DAFTAR" ] || [ -r "$DAFTAR" ] || { echo "Daftar debloat tidak ditemukan: $DAFTAR" >&2; exit 1; }
# APK hasil bangun sendiri; bila tidak ada, unduh rilis dari repo (tanpa perlu JDK).
if [ -z "${APK:-}" ]; then
  for a in release/app-release.apk debug/app-debug.apk; do [ -f "$DIR/../app/build/outputs/apk/$a" ] && { APK="$DIR/../app/build/outputs/apk/$a"; break; }; done
fi
if [ -z "${APK:-}" ]; then
  repo="$(sed -n 's/^repo=//p' "$DIR/../alamat.properties" | tr -d '\r')"
  [ -n "$repo" ] || { echo "APK belum ada. Bangun dulu: ./gradlew assembleDebug" >&2; exit 1; }
  APK="$(mktemp -d)/serambi-tv.apk"
  curl -fsSL "https://github.com/$repo/releases/latest/download/serambi-tv.apk" -o "$APK" || { echo "APK gagal diunduh" >&2; exit 1; }
fi
SVC=id.serambitv.azan/id.serambitv.azan.WatchService
sh_tv() { adb -s "$S" shell "$@" </dev/null | tr -d '\r'; }
simpan() { local f="$DIR/$1-$IP.txt"; shift; [ -f "$f" ] || printf '%s\n' "$@" > "$f"; }
adb connect "$S" >/dev/null
. "$DIR/berkas.sh"; ambil_catatan
bash "$DIR/cadangan.sh" "$IP" || exit 1
adb -s "$S" install -r "$APK" || { bash "$DIR/notif.sh" "$IP" gagal "$NEGARA" "$NOTIF"; echo "Pemasangan gagal" >&2; exit 1; }
# Layar "menyiapkan TV": membuka atau memajukan langkahnya (1-4).
layar() { sh_tv am start -W -n id.serambitv.azan/.PersiapanActivity --ei langkah "$1" >/dev/null; }
layar 2
lama="$(sh_tv settings get secure enabled_accessibility_services)"
on="$(sh_tv settings get secure accessibility_enabled)"
# layanan Serambi sendiri bukan keadaan awal TV
lain="$(printf '%s\n' "$lama" | tr ':' '\n' | grep -vxF -e null -e "$SVC" -e '' | paste -sd: -)"
if [ -z "$lain" ]; then case "$lama" in *serambitv*) on=0 ;; esac; fi
simpan nilai-awal "${lain:-null}" "$on"
daftar="$( { printf '%s\n' "$lama" | tr ':' '\n' | grep -vxF -e null -e "$SVC" -e ''; echo "$SVC"; } | paste -sd: - )"
sh_tv settings put secure enabled_accessibility_services "$daftar"
sh_tv settings put secure accessibility_enabled 1
simpan screensaver "$(sh_tv settings get secure screensaver_components)"
sh_tv settings put secure screensaver_components id.serambitv.azan/.JadwalDream
ANIMASI="window_animation_scale transition_animation_scale animator_duration_scale"
if [ -n "$CEPAT" ]; then
  simpan animasi $(for k in $ANIMASI; do sh_tv settings get global "$k"; done)
  for k in $ANIMASI; do sh_tv settings put global "$k" 0.5; done
fi
[ -z "$JAM24" ] || { simpan jam "$(sh_tv settings get system time_12_24)"; sh_tv settings put system time_12_24 24; }
[ -z "$DIAM" ] || { simpan diam "$(sh_tv settings get system screen_off_timeout)"; sh_tv settings put system screen_off_timeout $((DIAM*60000)); }
# Bila setupwraith ikut menjawab tombol Home, mematikan beranda bawaan bisa berujung reset pabrik.
if [ -n "$BERANDA" ] && sh_tv cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME | grep -q setupwraith; then
  echo "TV ini tidak aman untuk mengganti beranda bawaan. Beranda bawaan dibiarkan hidup; Serambi tetap tampil saat Home ditekan." >&2
  BERANDA=
fi
if [ -n "$BERANDA" ]; then
  menu() { sh_tv cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -n 1 | cut -d/ -f1; }
  awal="$(sh_tv cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -n 1)"
  case "$awal" in id.serambi*) ;; */*) simpan beranda "$awal" ;; esac
  sh_tv cmd package set-home-activity id.serambitv.azan/.BerandaActivity >/dev/null
  kini="$(menu)"
  case "$kini" in com.google.android.tvlauncher|com.google.android.apps.tv.launcherx|com.google.android.leanbacklauncher)
    sh_tv pm disable-user --user 0 "$kini" >/dev/null
    if [ "$(menu)" = id.serambitv.azan ]; then echo "$kini" >> "$DIR/dimatikan-$IP.txt"; else sh_tv pm enable "$kini" >/dev/null; fi ;;
  esac
  if [ "$(menu)" = id.serambitv.azan ]; then echo "Beranda Serambi aktif."; else echo "Beranda belum menjadi menu utama. Menu bawaan dibiarkan hidup." >&2; fi
fi
# Folder aplikasi sudah dibuat oleh layar persiapan, jadi berkas bisa disalin ke dalamnya.
# Rekaman azan bawaan paket, hanya bila TV belum punya rekaman sendiri.
if [ -d "$DIR/../suara-azan" ] && ! (S="$IP:5555"; . "$DIR/berkas.sh"; isi_berkas) | grep -q '\.mp3'; then
  bash "$DIR/suara.sh" "$IP" "$DIR/../suara-azan" subuh
fi
if [ -n "$DAFTAR" ]; then
  layar 3
  bash "$DIR/debloat.sh" "$IP" "$DAFTAR" --terapkan ${IKUT:+--ikut "$IKUT"} || echo "Debloat tidak selesai." >&2
fi
bash "$DIR/catat.sh" "$IP"
layar 4
sleep 5
# Tampilkan beranda: layanan Serambi membuka berandanya di atas beranda bawaan.
sh_tv input keyevent 3 >/dev/null
echo "Serambi TV terpasang."
bash "$DIR/notif.sh" "$IP" berhasil "$NEGARA" "$NOTIF"
