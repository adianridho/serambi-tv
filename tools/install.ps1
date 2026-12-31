# Pasang Serambi TV. Contoh: .\tools\install.ps1 -Ip 192.168.1.50 -Beranda -Jam24 -LayarDiamMenit 5
# -Cepat : animasi menu dua kali lebih cepat.
# -Daftar <berkas> [-Ikut paket] : debloat sesudah aplikasi terpasang, sehingga TV menampilkan kemajuannya.
# -Notif ya|tidak : kirim notif pemasangan ke pembuat (tanpa ini ditanyakan). -Negara untuk notif.
param([Parameter(Mandatory)][string]$Ip, [string]$Apk, [switch]$Beranda, [switch]$Jam24, [switch]$Cepat, [int]$LayarDiamMenit = 0, [string]$Negara, [string]$Notif, [string]$Daftar, [string[]]$Ikut = @())
if ($Daftar -and -not (Test-Path $Daftar)) { throw "Daftar debloat tidak ditemukan: $Daftar" }
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
# APK hasil bangun sendiri; bila tidak ada, unduh rilis dari repo (tanpa perlu JDK).
if (-not $Apk) {
    $Apk = @('release\app-release.apk', 'debug\app-debug.apk') | ForEach-Object { Join-Path $PSScriptRoot "..\app\build\outputs\apk\$_" } | Where-Object { Test-Path $_ } | Select-Object -First 1
}
if (-not $Apk) {
    $repo = "$((Get-Content (Join-Path $PSScriptRoot '..\alamat.properties') | Where-Object { $_ -match '^repo=' }) -replace '^repo=', '')".Trim()
    if (-not $repo) { throw "APK belum ada. Bangun dulu: .\gradlew.bat assembleDebug" }
    $Apk = Join-Path $env:TEMP 'serambi-tv.apk'
    Invoke-WebRequest "https://github.com/$repo/releases/latest/download/serambi-tv.apk" -OutFile $Apk -UseBasicParsing
}
$s = "${Ip}:5555"
$svc = "id.serambitv.azan/id.serambitv.azan.WatchService"
adb connect $s | Out-Null
. "$PSScriptRoot\berkas.ps1"
Ambil-Catatan $s $Ip
& "$PSScriptRoot\cadangan.ps1" -Ip $Ip
adb -s $s install -r $Apk
if ($LASTEXITCODE -ne 0) { & "$PSScriptRoot\notif.ps1" -Ip $Ip -Status gagal -Negara $Negara -Notif $Notif; throw "Pemasangan gagal" }

function Simpan($nama, $nilai) { $f = "$PSScriptRoot\$nama-$Ip.txt"; if (-not (Test-Path $f)) { Set-Content $f $nilai -Encoding ascii } }
# Layar "menyiapkan TV": membuka atau memajukan langkahnya (1-4).
function Layar($n) { adb -s $s shell am start -W -n id.serambitv.azan/.PersiapanActivity --ei langkah $n | Out-Null }
Layar 2
$lama = "$(adb -s $s shell settings get secure enabled_accessibility_services)".Trim()
$on = "$(adb -s $s shell settings get secure accessibility_enabled)".Trim()
# layanan lain yang sudah aktif tetap dipertahankan; layanan Serambi sendiri bukan keadaan awal TV
$lain = @($lama -split ':' | Where-Object { $_ -and $_ -ne 'null' -and $_ -ne $svc })
if ($lain) { Simpan 'nilai-awal' @(($lain -join ':'), $on) } else { Simpan 'nilai-awal' @('null', $(if ($lama -match 'serambitv') { '0' } else { $on })) }
$layanan = $lain + $svc
adb -s $s shell settings put secure enabled_accessibility_services ($layanan -join ':')
adb -s $s shell settings put secure accessibility_enabled 1
Simpan 'screensaver' "$(adb -s $s shell settings get secure screensaver_components)".Trim()
adb -s $s shell settings put secure screensaver_components id.serambitv.azan/.JadwalDream
$animasi = 'window_animation_scale', 'transition_animation_scale', 'animator_duration_scale'
if ($Cepat) {
    Simpan 'animasi' @($animasi | ForEach-Object { "$(adb -s $s shell settings get global $_)".Trim() })
    $animasi | ForEach-Object { adb -s $s shell settings put global $_ 0.5 }
}
if ($Jam24) { Simpan 'jam' "$(adb -s $s shell settings get system time_12_24)".Trim(); adb -s $s shell settings put system time_12_24 24 }
if ($LayarDiamMenit -gt 0) { Simpan 'diam' "$(adb -s $s shell settings get system screen_off_timeout)".Trim(); adb -s $s shell settings put system screen_off_timeout ($LayarDiamMenit * 60000) }

# Bila setupwraith ikut menjawab tombol Home, mematikan beranda bawaan bisa berujung reset pabrik.
if ($Beranda -and "$(adb -s $s shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME)" -match 'setupwraith') {
    Write-Warning "TV ini tidak aman untuk mengganti beranda bawaan. Beranda bawaan dibiarkan hidup; Serambi tetap tampil saat Home ditekan."
    $Beranda = $false
}
if ($Beranda) {
    $awal = "$(@(adb -s $s shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME)[-1])".Trim()
    if ($awal -match '/' -and $awal -notlike 'id.serambi*') { Simpan 'beranda' $awal }
    function Menu { $q = @(adb -s $s shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME); ("$($q[-1])".Trim() -split '/')[0] }
    adb -s $s shell cmd package set-home-activity id.serambitv.azan/.BerandaActivity | Out-Null
    $kini = Menu
    if ($kini -ne 'id.serambitv.azan') {
        $bawaan = 'com.google.android.tvlauncher', 'com.google.android.apps.tv.launcherx', 'com.google.android.leanbacklauncher'
        if ($bawaan -contains $kini) {
            adb -s $s shell pm disable-user --user 0 $kini | Out-Null
            if ((Menu) -eq 'id.serambitv.azan') { Add-Content "$PSScriptRoot\dimatikan-$Ip.txt" $kini -Encoding ascii }
            else { adb -s $s shell pm enable $kini | Out-Null }
        }
    }
    if ((Menu) -eq 'id.serambitv.azan') { Write-Host "Beranda Serambi aktif." } else { Write-Warning "Beranda belum menjadi menu utama. Menu bawaan dibiarkan hidup." }
}
# Folder aplikasi sudah dibuat oleh layar persiapan, jadi berkas bisa disalin ke dalamnya.
# Rekaman azan bawaan paket, hanya bila TV belum punya rekaman sendiri.
$suara = Join-Path $PSScriptRoot '..\suara-azan'
if ((Test-Path $suara) -and -not (Isi-Berkas $s | Select-String '\.mp3')) { & "$PSScriptRoot\suara.ps1" -Ip $Ip -Folder $suara -Subuh subuh }
if ($Daftar) {
    Layar 3
    try { & "$PSScriptRoot\debloat.ps1" -Ip $Ip -Daftar $Daftar -Ikut $Ikut -Terapkan }
    catch { Write-Warning "Debloat tidak selesai: $_" }
}
& "$PSScriptRoot\catat.ps1" -Ip $Ip
Layar 4
Start-Sleep 5
# Tampilkan beranda: layanan Serambi membuka berandanya di atas beranda bawaan.
adb -s $s shell input keyevent 3 | Out-Null
Write-Host "Serambi TV terpasang."
& "$PSScriptRoot\notif.ps1" -Ip $Ip -Negara $Negara -Notif $Notif
