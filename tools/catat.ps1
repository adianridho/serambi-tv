# Tulis catatan perubahan ke TV, agar "Kembalikan seperti semula" di TV bisa dipakai tanpa komputer.
param([Parameter(Mandatory)][string]$Ip)
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
$s = "${Ip}:5555"
# Tanpa aplikasi, folder buatan adb kelak tidak bisa dibaca aplikasi.
if (-not "$(adb -s $s shell pm path id.serambitv.azan)".Trim()) { return }
function Isi($nama) { $f = "$PSScriptRoot\$nama-$Ip.txt"; if (Test-Path $f) { @(Get-Content $f | ForEach-Object { $_.Trim() } | Where-Object { $_ }) } }
$baris = @()
Isi 'dimatikan' | ForEach-Object { $baris += "paket $_" }
Isi 'beranda' | ForEach-Object { $baris += "beranda $_" }
foreach ($x in @(@('screensaver', 'secure screensaver_components'), @('jam', 'system time_12_24'), @('diam', 'system screen_off_timeout'))) {
    if (-not (Test-Path "$PSScriptRoot\$($x[0])-$Ip.txt")) { continue }
    # Kosong berarti setelannya memang belum pernah diisi.
    $v = "$(Isi $x[0])"; if (-not $v) { $v = 'null' }
    if ($v -notlike 'id.serambitv*') { $baris += "atur $($x[1]) $v" }
}
$n = @(Isi 'animasi')
$animasi = 'window_animation_scale', 'transition_animation_scale', 'animator_duration_scale'
if ($n.Count -eq 3) { 0..2 | ForEach-Object { $baris += "atur global $($animasi[$_]) $($n[$_])" } }
# Aksesibilitas paling akhir: mengembalikannya mematikan layanan azan.
$a = @(Isi 'nilai-awal')
if ($a.Count -eq 2) { $baris += "atur secure enabled_accessibility_services $($a[0])"; $baris += "atur secure accessibility_enabled $($a[1])" }
$tmp = New-TemporaryFile
[IO.File]::WriteAllText($tmp.FullName, (($baris -join "`n") + "`n"))
$dir = '/sdcard/Android/data/id.serambitv.azan/files'
adb -s $s shell mkdir -p $dir | Out-Null
adb -s $s push $tmp.FullName "$dir/pulihkan.txt" 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) { Write-Warning "Catatan pemulihan tidak bisa ditulis ke TV. Pemulihan tetap bisa dari komputer ini." }
Remove-Item $tmp.FullName
