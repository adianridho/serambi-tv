param([Parameter(Mandatory)][string]$Ip, [string]$Apk)
# adb dari Android SDK bila belum ada di PATH.
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
if (-not $Apk) { $Apk = Join-Path $PSScriptRoot '..\app\build\outputs\apk\debug\app-debug.apk' }
$s = "${Ip}:5555"
$svc = "id.serambitv.azan/id.serambitv.azan.WatchService"
adb connect $s | Out-Null
adb -s $s install -r $Apk
if ($LASTEXITCODE -ne 0) { throw "Pemasangan gagal" }

$lama = "$(adb -s $s shell settings get secure enabled_accessibility_services)".Trim()
$on = "$(adb -s $s shell settings get secure accessibility_enabled)".Trim()
$simpan = "$PSScriptRoot\nilai-awal-$Ip.txt"
if (-not (Test-Path $simpan)) { Set-Content $simpan $lama, $on -Encoding ascii }

# layanan lain yang sudah aktif tetap dipertahankan
$daftar = @($lama -split ':' | Where-Object { $_ -and $_ -ne 'null' -and $_ -ne $svc }) + $svc
adb -s $s shell settings put secure enabled_accessibility_services ($daftar -join ':')
adb -s $s shell settings put secure accessibility_enabled 1
$layar = "$PSScriptRoot\screensaver-$Ip.txt"
if (-not (Test-Path $layar)) { Set-Content $layar "$(adb -s $s shell settings get secure screensaver_components)".Trim() -Encoding ascii }
adb -s $s shell settings put secure screensaver_components id.serambitv.azan/.JadwalDream
Write-Host "Serambi TV terpasang."
