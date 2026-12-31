# Menaruh berkas ke folder Serambi TV lewat aplikasinya sendiri (adb tidak boleh menulis langsung di sebagian TV Android 11).
# Dipakai suara.ps1, catat.ps1, dan install.ps1: . "$PSScriptRoot\berkas.ps1"
$UriBerkas = 'content://id.serambitv.azan.berkas'
function Isi-Berkas($s) { adb -s $s shell content query --uri "$UriBerkas/" 2>$null | ForEach-Object { "$_".Trim() } | Where-Object { $_ -match 'letak=' } }
function Kirim-Berkas($s, $berkas, $letak) {
    $sementara = '/data/local/tmp/serambi-kirim'
    # Nama berkas bisa memuat spasi atau tanda kutip.
    $uri = "$UriBerkas/" + ((($letak -split '/') | ForEach-Object { [uri]::EscapeDataString($_) -replace "'", '%27' -replace '\(', '%28' -replace '\)', '%29' -replace '!', '%21' -replace '\*', '%2A' }) -join '/')
    adb -s $s push $berkas $sementara 2>$null | Out-Null
    adb -s $s shell "content write --uri '$uri' < $sementara; rm -f $sementara" 2>$null | Out-Null
    $ukuran = (Get-Item -LiteralPath $berkas).Length
    $isi = @(Isi-Berkas $s)
    if ($isi | Where-Object { $_ -like "*ukuran=$ukuran, letak=*" -and $_.EndsWith("letak=$letak") }) { return $true }
    # Aplikasi 1.2 ke bawah belum punya pintu ini: salin langsung seperti dulu.
    if ("$(adb -s $s shell dumpsys package id.serambitv.azan)" -match 'BerkasProvider') { return $false }
    adb -s $s push $berkas "/sdcard/Android/data/id.serambitv.azan/files/$letak" 2>$null | Out-Null
    return $LASTEXITCODE -eq 0
}
# Catatan perubahan di TV disalin ke komputer ini. Tanpa ini, TV yang berganti IP atau dipasang dari folder lain tidak bisa dikembalikan.
function Ambil-Catatan($s, $Ip) {
    $baris = @(adb -s $s shell content read --uri "$UriBerkas/pulihkan.txt" 2>$null | ForEach-Object { "$_".Trim() } | Where-Object { $_ -match '^(paket|beranda|atur) \S' })
    if (-not $baris) { return }
    function Tulis-Catatan($nama, $isi) { Set-Content (Join-Path $PSScriptRoot "$nama-$Ip.txt") $isi -Encoding ascii }
    $f = Join-Path $PSScriptRoot "dimatikan-$Ip.txt"
    $paket = @($baris | Where-Object { $_ -match '^paket ' } | ForEach-Object { $_.Substring(6) }) + @(if (Test-Path $f) { Get-Content $f | ForEach-Object { $_.Trim() } | Where-Object { $_ } })
    if ($paket) { Tulis-Catatan 'dimatikan' @($paket | Select-Object -Unique) }
    $b = @($baris | Where-Object { $_ -match '^beranda ' }); if ($b) { Tulis-Catatan 'beranda' $b[0].Substring(8) }
    $atur = @{}
    foreach ($x in $baris) { if ($x -match '^atur (\S+) (\S+) ?(.*)$') { $atur[$Matches[2]] = $Matches[3] } }
    foreach ($k in @(@('screensaver', 'screensaver_components'), @('jam', 'time_12_24'), @('diam', 'screen_off_timeout'))) { if ($atur.ContainsKey($k[1])) { Tulis-Catatan $k[0] $atur[$k[1]] } }
    $animasi = 'window_animation_scale', 'transition_animation_scale', 'animator_duration_scale'
    if (@($animasi | Where-Object { $atur.ContainsKey($_) }).Count -eq 3) { Tulis-Catatan 'animasi' @($animasi | ForEach-Object { $atur[$_] }) }
    if ($atur.ContainsKey('accessibility_enabled')) { Tulis-Catatan 'nilai-awal' @($atur['enabled_accessibility_services'], $atur['accessibility_enabled']) }
}
