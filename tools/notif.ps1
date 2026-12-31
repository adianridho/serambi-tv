# Notif pemasangan ke pembuat Serambi TV, hanya bila disetujui. Enam data saja.
param([Parameter(Mandatory)][string]$Ip, [string]$Status = 'berhasil', [string]$Negara, [string]$Notif)
$url = ''
$cfg = Join-Path $PSScriptRoot '..\alamat.properties'
if (Test-Path $cfg) { $url = "$((Get-Content $cfg | Where-Object { $_ -match '^notif=' }) -replace '^notif=', '')".Trim() }
if (-not $url -or $Notif -eq 'tidak') { return }
$tanya = $Notif -ne 'ya'
if ($tanya -and [Console]::IsInputRedirected) { return }
$s = "${Ip}:5555"
# Huruf yang diterima penampung saja; selebihnya dibuang.
function Rapi($v) { $r = ("$v" -replace '[^A-Za-z0-9 ._()/-]', '' -replace '^[^A-Za-z0-9]+', '').Trim(); if (-not $r) { $r = 'tidak diketahui' }; if ($r.Length -gt 40) { $r = $r.Substring(0, 40) }; $r }
function Prop($n) { Rapi (adb -s $s shell getprop $n) }
if (-not $Negara -and $tanya) {
    'Pertanyaan terakhir, boleh dilewati dengan Enter: di negara mana TV ini dipasang?'
    $n = Read-Host 'Negara: 1) Indonesia 2) Malaysia 3) Singapura 4) Brunei 5) Lainnya'
    $Negara = @{ '1' = 'Indonesia'; '2' = 'Malaysia'; '3' = 'Singapura'; '4' = 'Brunei' }["$n"]
}
if (@('Indonesia', 'Malaysia', 'Singapura', 'Brunei') -notcontains $Negara) { $Negara = 'Lainnya' }
$versi = "$((adb -s $s shell dumpsys package id.serambitv.azan) | Select-String 'versionName=' | Select-Object -First 1)" -replace '.*versionName=', ''
$data = [ordered]@{ merek = Prop 'ro.product.manufacturer'; tipe = Prop 'ro.product.model'; android = Prop 'ro.build.version.release'; aplikasi = $(if ($versi.Trim()) { Rapi $versi } else { 'belum' }); negara = $Negara; status = $Status }
if ($tanya) {
    "Data yang dikirim ke pembuat Serambi TV (hanya ini):"
    $data.GetEnumerator() | ForEach-Object { "  $($_.Key): $($_.Value)" }
    if ((Read-Host 'Kirim? (y/t)') -ne 'y') { return }
}
try { Invoke-RestMethod -Uri $url -Method Post -ContentType 'application/json' -Body ($data | ConvertTo-Json -Compress) -TimeoutSec 15 | Out-Null; "Notif terkirim." } catch { "Notif tidak terkirim (tidak mengganggu pemasangan)." }
