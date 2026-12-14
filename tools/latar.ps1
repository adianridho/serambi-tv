# Ganti foto latar screensaver dengan foto sendiri. Tanpa -Folder: kembali ke foto bawaan.
param([Parameter(Mandatory)][string]$Ip, [string]$Folder)
# adb dari Android SDK bila belum ada di PATH.
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
$s = "${Ip}:5555"
$tujuan = "/sdcard/Android/data/id.serambitv.azan/files/latar"
adb connect $s | Out-Null
adb -s $s shell "rm -rf $tujuan; mkdir -p $tujuan"
if ($Folder) {
    foreach ($f in Get-ChildItem $Folder -File | Where-Object Extension -in ".jpg", ".jpeg", ".png") { adb -s $s push $f.FullName "$tujuan/$($f.Name)" | Out-Null }
}
"Foto sendiri di TV: $(@(adb -s $s shell ls $tujuan).Where({ $_ }).Count)"