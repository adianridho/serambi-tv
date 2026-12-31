param([Parameter(Mandatory)][string]$Ip)
# adb dari Android SDK bila belum ada di PATH.
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
$s = "${Ip}:5555"
adb connect $s | Out-Null
. "$PSScriptRoot\berkas.ps1"
Ambil-Catatan $s $Ip
$catatan = Join-Path $PSScriptRoot "dimatikan-$Ip.txt"
if (-not (Test-Path $catatan)) { "Tidak ada yang perlu dikembalikan."; return }
$sisa = @()
foreach ($p in Get-Content $catatan) {
    $hasil = "$(adb -s $s shell pm enable $p 2>&1)"
    if ($hasil -match 'enabled') { "hidup   $p" } else { $sisa += $p; "GAGAL   $p : $hasil" }
}
if ($sisa) { Set-Content $catatan $sisa -Encoding ascii } else { Remove-Item $catatan }
& "$PSScriptRoot\catat.ps1" -Ip $Ip
