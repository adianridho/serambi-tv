# Foto sendiri ke "Album pemilik". Tanpa -Folder: hapus foto kiriman komputer.
param([Parameter(Mandatory)][string]$Ip, [string]$Folder)
# adb dari Android SDK bila belum ada di PATH.
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
$s = "${Ip}:5555"
$tujuan = "/sdcard/Android/data/id.serambitv.azan/files/album"
adb connect $s | Out-Null
if (-not "$(adb -s $s shell pm path id.serambitv.azan)".Trim()) { throw "Serambi TV belum terpasang di TV. Pasang dulu dengan install.ps1." }
# Hanya kiriman komputer (pc-*) yang diganti; foto unggahan dari HP dibiarkan.
adb -s $s shell "mkdir -p $tujuan; rm -f $tujuan/pc-*"
if ($Folder) {
    foreach ($f in Get-ChildItem $Folder -File | Where-Object Extension -in ".jpg", ".jpeg", ".png") { adb -s $s push $f.FullName "$tujuan/pc-$($f.Name)" | Out-Null }
}
"Isi album di TV:"; adb -s $s shell ls $tujuan
"Di TV pilih Latar: Album pemilik."
