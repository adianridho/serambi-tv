#!/usr/bin/env bash
# Simpan cadangan kondisi TV di komputer ini: cadangan/<ip>/. Hanya membaca dari TV.
# Dipanggil otomatis oleh install.sh dan debloat.sh sebelum mengubah apa pun.
set -uo pipefail
IP="${1:?pakai: cadangan.sh <ip-tv>}"
DIR="$(cd "$(dirname "$0")" && pwd)"; S="$IP:5555"
sh_tv() { adb -s "$S" shell "$@" </dev/null | tr -d '\r'; }
adb connect "$S" >/dev/null
OUT="$DIR/../cadangan/$IP"; mkdir -p "$OUT"
# Potret pertama tidak pernah ditimpa: itulah keadaan sebelum diubah.
if [ ! -f "$OUT/awal.txt" ]; then
  model="$(sh_tv getprop ro.product.model)"
  [ -n "$model" ] || { echo "TV tidak bisa dibaca; cadangan belum dibuat. Tidak ada yang diubah." >&2; exit 1; }
  { echo "# Potret TV sebelum diubah, $(date '+%Y-%m-%d %H:%M')"
    echo "model=$model"; echo "android=$(sh_tv getprop ro.build.version.release)"
    echo "beranda=$(sh_tv cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME | tail -n 1)"
    for k in 'global window_animation_scale' 'global transition_animation_scale' 'global animator_duration_scale' \
             'secure screensaver_components' 'secure enabled_accessibility_services' 'secure accessibility_enabled' \
             'system time_12_24' 'system screen_off_timeout'; do echo "setelan $k=$(sh_tv settings get $k)"; done
    sh_tv pm list packages -d | sed 's/^package:/sudah-mati /'
  } > "$OUT/awal.txt"
fi
# Catatan perubahan disalin juga, karena skrip pemulihan menghapus aslinya.
for n in dimatikan nilai-awal screensaver jam diam beranda animasi; do
  [ -f "$DIR/$n-$IP.txt" ] && cp "$DIR/$n-$IP.txt" "$OUT/"
done
cat > "$OUT/BACA-SAYA.txt" <<TEKS
Cadangan TV $IP
awal.txt            : keadaan TV saat cadangan pertama dibuat
dimatikan-*.txt     : aplikasi yang dimatikan Serambi TV
Kembali ke awal (jalankan dari folder Serambi TV):
  1. Bila berkas catatan di tools/ sudah hilang, salin berkas *-$IP.txt dari folder ini ke tools/
  2. tools/restore.sh $IP      (hidupkan lagi aplikasi)
  3. tools/uninstall.sh $IP    (lepas Serambi TV, kembalikan setelan)
  Windows: .\\tools\\restore.ps1 -Ip $IP lalu .\\tools\\uninstall.ps1 -Ip $IP
TEKS
echo "Cadangan tersimpan di $OUT"
