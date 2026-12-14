param([Parameter(Mandatory)][string]$Ip)
# adb dari Android SDK bila belum ada di PATH.
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
$s = "${Ip}:5555"
adb connect $s | Out-Null
$simpan = "$PSScriptRoot\nilai-awal-$Ip.txt"
if (Test-Path $simpan) {
    $lama, $on = Get-Content $simpan
    if ($lama -eq 'null' -or -not $lama) { adb -s $s shell settings delete secure enabled_accessibility_services }
    else { adb -s $s shell settings put secure enabled_accessibility_services $lama }
    if ($on -eq '0' -or $on -eq '1') { adb -s $s shell settings put secure accessibility_enabled $on }
    Remove-Item $simpan
}
# Menu bawaan dihidupkan dulu agar TV tidak tanpa menu utama.
adb -s $s shell pm enable com.google.android.tvlauncher
$layar = "$PSScriptRoot\screensaver-$Ip.txt"
$awal = "com.google.android.backdrop/.Backdrop"
if (Test-Path $layar) { $isi = "$(Get-Content $layar)".Trim(); if ($isi -and $isi -ne 'null' -and $isi -notlike 'id.serambitv*') { $awal = $isi }; Remove-Item $layar }
adb -s $s shell settings put secure screensaver_components $awal
adb -s $s uninstall id.serambitv.azan
