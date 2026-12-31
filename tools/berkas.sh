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
  isi_berkas | grep -F "ukuran=$(wc -c < "$1" | tr -d ' '), letak=" | grep -qF "letak=$2"
}
