# Pasang Serambi TV otomatis: siapkan adb, cari TV, sambung, pasang. Dipanggil oleh Pasang-Serambi-TV.bat
param(
    [ValidateSet('pasang','aplikasi','kembali')][string]$Aksi = 'pasang',
    [switch]$Uji, [switch]$Ya, [string[]]$Prefixes,
    [string]$UrlAdb = 'https://dl.google.com/android/repository/platform-tools-latest-windows.zip'
)
$Akar = $PSScriptRoot
try { [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12 } catch {}

function Tulis($t) { Write-Host $t }
function Gagal($t) { Write-Host ''; Write-Host "GAGAL: $t" -ForegroundColor Red; exit 1 }
function Tanya($pesan, $awal) {
    if ($Ya) { return $awal }
    $j = Read-Host $pesan
    if ([string]::IsNullOrWhiteSpace($j)) { return $awal }
    return $j.Trim()
}

# --- 1. adb
function Cari-AdbDir {
    $c = Get-Command adb -ErrorAction SilentlyContinue
    if ($c) { return (Split-Path $c.Source -Parent) }
    foreach ($d in @("$Akar\platform-tools", "$env:LOCALAPPDATA\Android\Sdk\platform-tools")) {
        if (Test-Path "$d\adb.exe") { return $d }
    }
    return $null
}
function Unduh-Adb {
    Tulis 'Komputer ini perlu satu alat kecil resmi dari Google supaya bisa tersambung ke TV.'
    $j = Tanya 'Tekan Enter untuk mengunduhnya sekarang (sekitar 7 MB), atau ketik T untuk batal' 'y'
    if ($j -match '^[tTnN]') { Gagal 'Alat itu diperlukan. Jalankan lagi, lalu tekan Enter saat ditanya.' }
    $zip = Join-Path $env:TEMP 'platform-tools-serambi.zip'
    try {
        Tulis 'Mengunduh...'
        (New-Object Net.WebClient).DownloadFile($UrlAdb, $zip)
        Expand-Archive -Path $zip -DestinationPath $Akar -Force -ErrorAction Stop
    } catch {
        Gagal "Tidak bisa mengunduh alat dari Google: $($_.Exception.Message). Periksa internet lalu coba lagi."
    } finally {
        Remove-Item $zip -ErrorAction SilentlyContinue
    }
    if (-not (Test-Path "$Akar\platform-tools\adb.exe")) { Gagal 'Alat dari Google tidak ditemukan setelah diunduh. Coba jalankan lagi.' }
    Tulis 'Alat sudah siap.'
    return "$Akar\platform-tools"
}
$adbDir = Cari-AdbDir
if (-not $adbDir) { $adbDir = Unduh-Adb }
$env:Path = "$adbDir;$env:Path"
. "$Akar\tools\ramah.ps1"

# --- 2. cari TV di jaringan (port 5555 terbuka = debugging jaringan menyala)
function Cari-TV {
    $pre = $Prefixes
    if (-not $pre) {
        $pre = @(Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
            Where-Object { $_.IPAddress -notmatch '^(127|169\.254)\.' } |
            ForEach-Object { ($_.IPAddress -split '\.')[0..2] -join '.' } | Select-Object -Unique)
    }
    $hasil = @()
    foreach ($p in $pre) {
        $t = 1..254 | ForEach-Object {
            $c = New-Object Net.Sockets.TcpClient
            [pscustomobject]@{ Ip = "$p.$_"; C = $c; R = $c.BeginConnect("$p.$_", 5555, $null, $null) }
        }
        Start-Sleep -Milliseconds 900
        foreach ($x in $t) {
            if ($x.R.IsCompleted) { try { $x.C.EndConnect($x.R); if ($x.C.Connected) { $hasil += $x.Ip } } catch {} }
            $x.C.Close()
        }
    }
    return $hasil
}
Tulis 'Mencari TV di jaringan Anda...'
$ada = @(Cari-TV)
if ($ada.Count -eq 1) {
    Tulis "TV ditemukan ($($ada[0]))."
    $ip = Tanya 'Tekan Enter untuk lanjut' $ada[0]
} elseif ($ada.Count -gt 1) {
    Tulis 'Ditemukan beberapa TV. Alamat TV Anda bisa dilihat di TV: Pengaturan > Jaringan.'
    $i = 0; foreach ($a in $ada) { $i++; Tulis "  $i. $a" }
    $n = Tanya 'Ketik nomor TV Anda' '1'
    if ($n -notmatch '^\d+$' -or [int]$n -lt 1 -or [int]$n -gt $ada.Count) { Gagal 'Nomor tidak dikenal.' }
    $ip = $ada[[int]$n - 1]
} else {
    Tulis 'TV belum ditemukan. Periksa dua hal ini:'
    Tulis '  1. TV dan komputer memakai Wi-Fi yang sama.'
    Tulis '  2. USB debugging di TV sudah dinyalakan (caranya ada di BACA-DULU.txt).'
    Tulis 'Alamat IP TV bisa dilihat di TV: Pengaturan > Jaringan.'
    $ip = Tanya 'Ketik alamat IP TV (contoh 192.168.1.50)' ''
}
if ($ip -notmatch '^\d{1,3}(\.\d{1,3}){3}$') { Gagal 'Alamat IP TV tidak valid.' }
if ($Uji) { Tulis "[UJI] TV: $ip. Berhenti sebelum menyambung."; exit 0 }

# --- 3. sambung dan minta izin di layar TV
$s = "${ip}:5555"
$ok = $false
for ($i = 1; $i -le 4; $i++) {
    adb connect $s 2>&1 | Out-Null
    $baris = ((adb devices 2>&1 | Out-String) -split "`r?`n") | Where-Object { $_ -match ('^' + [regex]::Escape($s) + '\s') } | Select-Object -First 1
    if ($baris -match '\sdevice\s*$') { $ok = $true; break }
    if ($baris -match 'unauthorized') {
        Tulis "Lihat layar TV: muncul 'Izinkan USB debugging?'. Pilih 'Selalu izinkan dari komputer ini', lalu OK."
        Read-Host 'Tekan Enter setelah mengizinkan' | Out-Null
    } else { Start-Sleep 2 }
}
if (-not $ok) { Gagal "Tidak bisa tersambung ke TV di $ip. Cek IP-nya, debugging di TV, dan jaringan yang sama." }
Tulis "Tersambung ke TV ($ip)."

# --- 4. kerjakan
try {
    if ($Aksi -eq 'pasang') {
        $pilih = $null
        if (-not $Ya) {
            Tulis ''
            Tulis 'Sebuah jendela akan terbuka. Kalau bingung, klik saja "Pakai saran kami".'
            Tulis '(Bila tidak terlihat, cek di balik jendela lain.)'
            try { $pilih = & "$Akar\tools\pilih-aplikasi.ps1" -Ip $ip -Pilihan | Select-Object -Last 1 }
            catch { Tulis "Pilihan aplikasi dilewati: $($_.Exception.Message)" }
        }
        $opsi = @{ Ip = $ip; Apk = "$Akar\serambi-tv.apk" }
        if ($pilih -and $pilih.Matikan) {
            $opsi.Daftar = Join-Path $env:TEMP "serambi-pilihan-$ip.txt"; $opsi.Ikut = $pilih.Matikan
            Set-Content $opsi.Daftar $pilih.Matikan -Encoding ascii
        }
        Tulis ''
        Tulis 'Memasang. Tunggu sebentar, jangan matikan TV...'
        & "$Akar\tools\install.ps1" @opsi | Ramah
        if ($opsi.Daftar) { Remove-Item $opsi.Daftar -ErrorAction SilentlyContinue }
        if ($pilih -and $pilih.Hidupkan) { & "$Akar\tools\terapkan-pilihan.ps1" -Ip $ip -Hidupkan $pilih.Hidupkan | Ramah }
        Tulis ''
        Tulis 'SELESAI. Di TV, pilih kota lewat ajakan di beranda. Setelah selesai menguji, matikan USB debugging di TV.'
    } elseif ($Aksi -eq 'aplikasi') {
        Tulis 'Jendela pilihan sedang dibuka. Bila tidak terlihat, cek di balik jendela lain.'
        & "$Akar\tools\pilih-aplikasi.ps1" -Ip $ip | Ramah
    } else {
        & "$Akar\tools\restore.ps1" -Ip $ip | Ramah
        & "$Akar\tools\uninstall.ps1" -Ip $ip | Ramah
        Tulis ''
        Tulis 'SELESAI. TV dikembalikan seperti semula. Matikan USB debugging di TV.'
    }
} catch { Gagal $_.Exception.Message }
