# Tampilkan rencana debloat; baru dijalankan bila diberi -Terapkan.
#   .\tools\debloat.ps1 -Ip 192.168.1.50 -Daftar <berkas>                      (rencana saja)
#   .\tools\debloat.ps1 -Ip 192.168.1.50 -Daftar <berkas> -Terapkan
#   -Ikut paket1,paket2 : setujui paket bertanda TANYA
param([Parameter(Mandatory)][string]$Ip, [Parameter(Mandatory)][string]$Daftar, [string[]]$Ikut = @(), [switch]$Terapkan)
$ErrorActionPreference = 'Stop'
$Ikut = @($Ikut | ForEach-Object { $_ -split ',' })
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
function Pola($nama) { @(Get-Content (Join-Path $PSScriptRoot "debloat\$nama") | Where-Object { $_ -and $_ -notmatch '^\s*#' }) }
function Cocok($paket, $pola) { foreach ($r in $pola) { if ($paket -cmatch $r) { return $true } }; return $false }
$lindungi = Pola 'lindungi.txt'; $tanya = Pola 'tanya.txt'
$isi = @(Get-Content $Daftar | ForEach-Object { ($_ -split '#')[0].Trim() } | Where-Object { $_ } | Select-Object -Unique)
$rusak = @($isi | Where-Object { $_ -notmatch '^[A-Za-z_]\w*(\.\w+)+$' })
if ($rusak) { throw "Daftar ditolak, bukan nama paket: $($rusak -join ', ')" }
if (-not $isi) { throw "Daftar kosong: $Daftar" }

$ErrorActionPreference = 'Continue'
$s = "${Ip}:5555"
adb connect $s | Out-Null
$ada = @((adb -s $s shell pm list packages -e) | ForEach-Object { "$_".Trim() -replace '^package:', '' })
if ($ada.Count -lt 5) { throw "Tidak bisa membaca daftar aplikasi dari TV. Tidak ada yang diubah." }
$kueri = @(adb -s $s shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME)
$beranda = ("$($kueri[-1])".Trim() -split '/')[0]
if ($beranda -notmatch '\.') { $beranda = '' }
$bawaan = 'com.google.android.tvlauncher', 'com.google.android.apps.tv.launcherx', 'com.google.android.leanbacklauncher', 'com.mitv.tvhome.atv'

$matikan = @()
foreach ($p in $isi) {
    if (Cocok $p $lindungi) { "LINDUNGI $p" }
    elseif ($ada -cnotcontains $p) { "LEWATI   $p (tidak ada atau sudah mati)" }
    elseif ($p -eq $beranda) { "LINDUNGI $p (sedang menjadi menu utama)" }
    elseif (($bawaan -contains $p) -and 'id.serambitv.azan', 'id.serambi.tvhome' -notcontains $beranda) { "LINDUNGI $p (menu bawaan, beranda Serambi belum aktif)" }
    elseif ((Cocok $p $tanya) -and ($Ikut -notcontains $p)) { "TANYA    $p (tidak dimatikan tanpa -Ikut)" }
    else { $matikan += $p; "MATIKAN  $p" }
}
if (-not $Terapkan) { "Rencana saja: $($matikan.Count) paket akan dimatikan. Belum ada yang diubah."; return }
& "$PSScriptRoot\cadangan.ps1" -Ip $Ip
$catatan = Join-Path $PSScriptRoot "dimatikan-$Ip.txt"
foreach ($p in $matikan) {
    $hasil = "$(adb -s $s shell pm disable-user --user 0 $p 2>&1)"
    if ($hasil -match 'disabled') { Add-Content $catatan $p -Encoding ascii; "mati    $p" } else { "GAGAL   $p : $hasil" }
}
& "$PSScriptRoot\catat.ps1" -Ip $Ip
& "$PSScriptRoot\cadangan.ps1" -Ip $Ip
