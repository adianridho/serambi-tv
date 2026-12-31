# Lepas Serambi TV dan kembalikan pengaturan awal.
param([Parameter(Mandatory)][string]$Ip)
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
$s = "${Ip}:5555"
adb connect $s | Out-Null
. "$PSScriptRoot\berkas.ps1"
Ambil-Catatan $s $Ip
function Baca($nama) { $f = "$PSScriptRoot\$nama-$Ip.txt"; if (Test-Path $f) { @(Get-Content $f); Remove-Item $f } }
# Menu bawaan dihidupkan dulu agar TV tidak tanpa menu utama.
$asal = @(if (Test-Path "$PSScriptRoot\beranda-$Ip.txt") { ("$(@(Get-Content "$PSScriptRoot\beranda-$Ip.txt")[0])" -split '/')[0].Trim() }) | Where-Object { $_ }
foreach ($p in @('com.google.android.tvlauncher', 'com.google.android.apps.tv.launcherx', 'com.google.android.leanbacklauncher', 'com.mitv.tvhome.atv') + $asal) { adb -s $s shell pm enable $p 2>$null | Out-Null }
$a = @(Baca 'nilai-awal')
if ($a.Count) {
    if ($a[0] -eq 'null' -or -not $a[0]) { adb -s $s shell settings delete secure enabled_accessibility_services }
    else { adb -s $s shell settings put secure enabled_accessibility_services $a[0] }
    if ($a[1] -eq '0' -or $a[1] -eq '1') { adb -s $s shell settings put secure accessibility_enabled $a[1] }
}
$layar = "$(Baca 'screensaver')".Trim()
if (-not $layar -or $layar -eq 'null' -or $layar -like 'id.serambitv*') { $layar = 'com.google.android.backdrop/.Backdrop' }
adb -s $s shell settings put secure screensaver_components $layar
foreach ($x in @(@('jam', 'time_12_24'), @('diam', 'screen_off_timeout'))) {
    $v = "$(Baca $x[0])".Trim()
    if ($v -eq 'null') { adb -s $s shell settings delete system $x[1] } elseif ($v) { adb -s $s shell settings put system $x[1] $v }
}
$a = @(Baca 'animasi')
$animasi = 'window_animation_scale', 'transition_animation_scale', 'animator_duration_scale'
for ($i = 0; $i -lt $a.Count; $i++) {
    $v = "$($a[$i])".Trim()
    if ($v -eq 'null') { adb -s $s shell settings delete global $animasi[$i] } elseif ($v) { adb -s $s shell settings put global $animasi[$i] $v }
}
Baca 'beranda' | Out-Null
adb -s $s uninstall id.serambi.tvhome 2>$null | Out-Null # beranda versi 1.0, biasanya tidak ada
adb -s $s uninstall id.serambitv.azan
Write-Host "Selesai. Untuk menghidupkan aplikasi yang didebloat: .\tools\restore.ps1 -Ip $Ip"
