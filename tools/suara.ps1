param([Parameter(Mandatory)][string]$Ip, [Parameter(Mandatory)][string]$Folder, [string]$Subuh = "Khusus Subuh")
# adb dari Android SDK bila belum ada di PATH.
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
$s = "${Ip}:5555"
. "$PSScriptRoot\berkas.ps1"
adb connect $s | Out-Null
if (-not "$(adb -s $s shell pm path id.serambitv.azan)".Trim()) { throw "Serambi TV belum terpasang di TV. Pasang dulu dengan install.ps1." }
$gagal = 0
foreach ($f in Get-ChildItem $Folder -File -Filter *.mp3) { if (-not (Kirim-Berkas $s $f.FullName "adzan/$($f.Name)")) { $gagal++; Write-Warning "Gagal menyalin $($f.Name)" } }
$dirSubuh = Join-Path $Folder $Subuh
if (Test-Path $dirSubuh) {
    foreach ($f in Get-ChildItem $dirSubuh -File -Filter *.mp3) { if (-not (Kirim-Berkas $s $f.FullName "adzan/subuh/$($f.Name)")) { $gagal++; Write-Warning "Gagal menyalin $($f.Name)" } }
}
$isi = @(Isi-Berkas $s)
"Rekaman azan di TV: $(@($isi | Where-Object { $_ -match 'letak=adzan/[^/]+\.mp3$' }).Count) umum, $(@($isi | Where-Object { $_ -match 'letak=adzan/subuh/' }).Count) Subuh$(if ($gagal) { ", $gagal gagal" })"
