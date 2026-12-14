# Pasang Serambi TV. Contoh: .\tools\install.ps1 -Ip 192.168.1.50 -Beranda -Jam24 -LayarDiamMenit 5
param([Parameter(Mandatory)][string]$Ip, [string]$Apk, [switch]$Beranda, [string]$BerandaApk, [switch]$Jam24, [int]$LayarDiamMenit = 0)
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
if (-not $Apk) { $Apk = Join-Path $PSScriptRoot '..\app\build\outputs\apk\debug\app-debug.apk' }
if (-not $BerandaApk) { $BerandaApk = Join-Path $PSScriptRoot '..\beranda\app\build\outputs\apk\release\app-release.apk' }
$s = "${Ip}:5555"
$svc = "id.serambitv.azan/id.serambitv.azan.WatchService"
adb connect $s | Out-Null
adb -s $s install -r $Apk
if ($LASTEXITCODE -ne 0) { throw "Pemasangan gagal" }

function Simpan($nama, $nilai) { $f = "$PSScriptRoot\$nama-$Ip.txt"; if (-not (Test-Path $f)) { Set-Content $f $nilai -Encoding ascii } }
$lama = "$(adb -s $s shell settings get secure enabled_accessibility_services)".Trim()
$on = "$(adb -s $s shell settings get secure accessibility_enabled)".Trim()
Simpan 'nilai-awal' @($lama, $on)
# layanan lain yang sudah aktif tetap dipertahankan
$daftar = @($lama -split ':' | Where-Object { $_ -and $_ -ne 'null' -and $_ -ne $svc }) + $svc
adb -s $s shell settings put secure enabled_accessibility_services ($daftar -join ':')
adb -s $s shell settings put secure accessibility_enabled 1
Simpan 'screensaver' "$(adb -s $s shell settings get secure screensaver_components)".Trim()
adb -s $s shell settings put secure screensaver_components id.serambitv.azan/.JadwalDream
if ($Jam24) { Simpan 'jam' "$(adb -s $s shell settings get system time_12_24)".Trim(); adb -s $s shell settings put system time_12_24 24 }
if ($LayarDiamMenit -gt 0) { Simpan 'diam' "$(adb -s $s shell settings get system screen_off_timeout)".Trim(); adb -s $s shell settings put system screen_off_timeout ($LayarDiamMenit * 60000) }

if ($Beranda) {
    adb -s $s install -r $BerandaApk
    if ($LASTEXITCODE -ne 0) { throw "Pemasangan beranda gagal; menu bawaan tidak diubah" }
    function Menu { $q = @(adb -s $s shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME); ("$($q[-1])".Trim() -split '/')[0] }
    adb -s $s shell cmd package set-home-activity id.serambi.tvhome/com.gathin.tvhome.MainActivity | Out-Null
    $kini = Menu
    if ($kini -ne 'id.serambi.tvhome') {
        $bawaan = 'com.google.android.tvlauncher', 'com.google.android.apps.tv.launcherx', 'com.google.android.leanbacklauncher'
        if ($bawaan -contains $kini) {
            adb -s $s shell pm disable-user --user 0 $kini | Out-Null
            if ((Menu) -eq 'id.serambi.tvhome') { Add-Content "$PSScriptRoot\dimatikan-$Ip.txt" $kini -Encoding ascii }
            else { adb -s $s shell pm enable $kini | Out-Null }
        }
    }
    if ((Menu) -eq 'id.serambi.tvhome') { Write-Host "Beranda Serambi aktif." } else { Write-Warning "Beranda belum menjadi menu utama. Menu bawaan dibiarkan hidup." }
}
Write-Host "Serambi TV terpasang."
