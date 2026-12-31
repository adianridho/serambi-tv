# Menaruh berkas ke folder Serambi TV lewat aplikasinya sendiri (adb tidak boleh menulis langsung di sebagian TV Android 11).
# Dipakai suara.sh, catat.sh, dan install.sh:  . "$DIR/berkas.sh"   (memerlukan $S = ip:5555)
URI_BERKAS=content://id.serambitv.azan.berkas
isi_berkas() { adb -s "$S" shell content query --uri "$URI_BERKAS/" </dev/null 2>/dev/null | tr -d '\r' | grep 'letak='; }
kirim_berkas() { # <berkas> <letak>
  local uri="" i c LC_ALL=C sementara=/data/local/tmp/serambi-kirim
  for ((i = 0; i < ${#2}; i++)); do
    c="${2:i:1}"
    case "$c" in [a-zA-Z0-9._~/-]) uri="$uri$c" ;; *) uri="$uri$(printf '%s' "$c" | od -An -tx1 | tr -d ' \n' | sed 's/../%&/g')" ;; esac
  done
  adb -s "$S" push "$1" "$sementara" </dev/null >/dev/null 2>&1
  adb -s "$S" shell "content write --uri '$URI_BERKAS/$uri' < $sementara; rm -f $sementara" </dev/null >/dev/null 2>&1
  isi_berkas | grep -F "ukuran=$(wc -c < "$1" | tr -d ' '), letak=" | grep -qF "letak=$2" && return 0
  # Aplikasi 1.2 ke bawah belum punya pintu ini: salin langsung seperti dulu.
  case "$(adb -s "$S" shell dumpsys package id.serambitv.azan </dev/null 2>/dev/null)" in *BerkasProvider*) return 1 ;; esac
  adb -s "$S" push "$1" "/sdcard/Android/data/id.serambitv.azan/files/$2" </dev/null >/dev/null 2>&1
}
# Catatan perubahan di TV disalin ke komputer ini (TV berganti IP, atau dipasang dari folder lain). Memerlukan $S, $DIR, $IP.
ambil_catatan() {
  local isi v k x n
  isi="$(adb -s "$S" shell content read --uri "$URI_BERKAS/pulihkan.txt" </dev/null 2>/dev/null | tr -d '\r' | grep -E '^(paket|beranda|atur) [^ ]')" || return 0
  atur_isi() { printf '%s\n' "$isi" | sed -n "s/^atur [a-z]* $1 *//p" | head -1; }
  atur_ada() { printf '%s\n' "$isi" | grep -q "^atur [a-z]* $1\( \|$\)"; }
  v="$( { printf '%s\n' "$isi" | sed -n 's/^paket //p'; tr -d '\r' < "$DIR/dimatikan-$IP.txt" 2>/dev/null; } | awk 'NF && !a[$0]++')"
  [ -z "$v" ] || printf '%s\n' "$v" > "$DIR/dimatikan-$IP.txt"
  v="$(printf '%s\n' "$isi" | sed -n 's/^beranda //p' | head -1)"; [ -z "$v" ] || printf '%s\n' "$v" > "$DIR/beranda-$IP.txt"
  for x in screensaver:screensaver_components jam:time_12_24 diam:screen_off_timeout; do
    ! atur_ada "${x#*:}" || atur_isi "${x#*:}" > "$DIR/${x%%:*}-$IP.txt"
  done
  n=0; for k in window_animation_scale transition_animation_scale animator_duration_scale; do ! atur_ada "$k" || n=$((n+1)); done
  [ $n -ne 3 ] || for k in window_animation_scale transition_animation_scale animator_duration_scale; do atur_isi "$k"; done > "$DIR/animasi-$IP.txt"
  ! atur_ada accessibility_enabled || { atur_isi enabled_accessibility_services; atur_isi accessibility_enabled; } > "$DIR/nilai-awal-$IP.txt"
}
