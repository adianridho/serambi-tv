# Simpan cadangan kondisi TV di komputer ini: cadangan\<ip>\. Hanya membaca dari TV.
# Dipanggil otomatis oleh install.ps1 dan debloat.ps1 sebelum mengubah apa pun.
param([Parameter(Mandatory)][string]$Ip)
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
$s = "${Ip}:5555"
adb connect $s | Out-Null
function Tanya($perintah) { "$(adb -s $s shell $perintah)".Trim() }
$dir = Join-Path $PSScriptRoot "..\cadangan\$Ip"
New-Item -ItemType Directory -Force $dir | Out-Null
$awal = Join-Path $dir 'awal.txt'
# Potret pertama tidak pernah ditimpa: itulah keadaan sebelum diubah.
if (-not (Test-Path $awal)) {
    $model = Tanya 'getprop ro.product.model'
    if (-not $model) { throw "TV tidak bisa dibaca; cadangan belum dibuat. Tidak ada yang diubah." }
    $isi = @("# Potret TV sebelum diubah, $(Get-Date -Format 'yyyy-MM-dd HH:mm')", "model=$model", "android=$(Tanya 'getprop ro.build.version.release')")
    $isi += "beranda=$(@(adb -s $s shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME)[-1])".Trim()
    foreach ($k in 'global window_animation_scale', 'global transition_animation_scale', 'global animator_duration_scale',
                   'secure screensaver_components', 'secure enabled_accessibility_services', 'secure accessibility_enabled',
                   'system time_12_24', 'system screen_off_timeout') { $isi += "setelan $k=$(Tanya "settings get $k")" }
    $isi += @(adb -s $s shell pm list packages -d) | ForEach-Object { "sudah-mati $("$_".Trim() -replace '^package:', '')" }
    Set-Content $awal $isi -Encoding ascii
}
# Catatan perubahan disalin juga, karena skrip pemulihan menghapus aslinya.
foreach ($n in 'dimatikan', 'nilai-awal', 'screensaver', 'jam', 'diam', 'beranda', 'animasi') {
    $f = Join-Path $PSScriptRoot "$n-$Ip.txt"
    if (Test-Path $f) { Copy-Item $f $dir -Force }
}
Set-Content (Join-Path $dir 'BACA-SAYA.txt') -Encoding ascii @(
    "Cadangan TV $Ip",
    "awal.txt            : keadaan TV saat cadangan pertama dibuat",
    "dimatikan-*.txt     : aplikasi yang dimatikan Serambi TV",
    "Kembali ke awal (jalankan dari folder Serambi TV):",
    "  1. Bila berkas catatan di tools\ sudah hilang, salin berkas *-$Ip.txt dari folder ini ke tools\",
    "  2. .\tools\restore.ps1 -Ip $Ip      (hidupkan lagi aplikasi)",
    "  3. .\tools\uninstall.ps1 -Ip $Ip    (lepas Serambi TV, kembalikan setelan)",
    "  Mac/Linux: tools/restore.sh $Ip lalu tools/uninstall.sh $Ip")
"Cadangan tersimpan di $((Resolve-Path $dir).Path)"
