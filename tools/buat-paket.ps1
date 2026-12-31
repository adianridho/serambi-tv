# Menyusun paket satu klik untuk Windows: rilis\paket-pasang\Serambi-TV.zip
#   .\tools\buat-paket.ps1 [-Apk app\build\outputs\apk\release\app-release.apk]
# Catatan TV milik pembuat (tools\*-<ip>.txt, cadangan\) dan kunci tidak pernah ikut.
param([string]$Apk = (Join-Path $PSScriptRoot '..\app\build\outputs\apk\release\app-release.apk'))
$ErrorActionPreference = 'Stop'
$akar = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
if (-not (Test-Path $Apk)) { throw "APK belum ada: $Apk. Bangun dulu: .\gradlew.bat assembleRelease" }
$keluar = Join-Path $akar 'rilis\paket-pasang'; $zip = Join-Path $keluar 'Serambi-TV.zip'
$kerja = Join-Path $env:TEMP "serambi-paket-$PID"; $d = "$kerja\Serambi-TV"
New-Item -ItemType Directory -Force "$d\berkas\tools", $keluar | Out-Null
try {
    Copy-Item "$akar\pemasang\Pasang-Serambi-TV.bat" $d
    Copy-Item "$akar\pemasang\pasang-otomatis.ps1", "$akar\alamat.properties" "$d\berkas"
    Copy-Item $Apk "$d\berkas\serambi-tv.apk"
    Copy-Item "$akar\suara-azan" "$d\berkas" -Recurse
    Copy-Item "$akar\LICENSE", "$akar\THIRD_PARTY.md" "$d\berkas"
    Get-ChildItem "$akar\tools" -File | Where-Object { $_.Name -notmatch '-\d+\.\d+\.\d+\.\d+\.txt$' } | Copy-Item -Destination "$d\berkas\tools"
    Copy-Item "$akar\tools\debloat" "$d\berkas\tools" -Recurse
    $hash = (Get-FileHash "$d\berkas\serambi-tv.apk").Hash.ToLower()
    $baca = [IO.File]::ReadAllText("$akar\pemasang\BACA-DULU.txt").Replace("`r`n", "`n").Replace('@HASH@', $hash).Replace("`n", "`r`n")
    [IO.File]::WriteAllText("$d\BACA-DULU.txt", $baca, (New-Object Text.UTF8Encoding $true))
    Compress-Archive -Path $d -DestinationPath $zip -Force
    # Folder siap klik di samping ZIP; catatan TV yang sudah ada di dalamnya dibiarkan.
    Copy-Item $d $keluar -Recurse -Force
} finally { Remove-Item -LiteralPath $kerja -Recurse -Force -ErrorAction SilentlyContinue }
"Paket siap: $zip"
"SHA-256 APK: $hash"
