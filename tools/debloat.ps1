param([Parameter(Mandatory)][string]$Ip, [Parameter(Mandatory)][string]$Daftar)
# adb dari Android SDK bila belum ada di PATH.
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
$s = "${Ip}:5555"
adb connect $s | Out-Null
$ada = (adb -s $s shell pm list packages -e) -replace 'package:', ''
$catatan = Join-Path $PSScriptRoot "dimatikan-$Ip.txt"
foreach ($baris in Get-Content $Daftar) {
    $p = ($baris -split '#')[0].Trim()
    if (-not $p) { continue }
    if ($ada -notcontains $p) { "lewati  $p (tidak ada atau sudah mati)"; continue }
    $hasil = "$(adb -s $s shell pm disable-user --user 0 $p 2>&1)"
    if ($hasil -match 'disabled') { Add-Content $catatan $p -Encoding ascii; "mati    $p" } else { "GAGAL   $p : $hasil" }
}
