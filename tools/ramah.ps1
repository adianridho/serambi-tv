# Mengganti keluaran teknis skrip dengan kalimat biasa untuk jendela pemasang.  ... | Ramah
$NamaRamah = @(Get-Content "$PSScriptRoot\debloat\pilihan.txt" | Where-Object { $_ -and $_ -notmatch '^\s*#' } | ForEach-Object { $k = $_ -split '\|'; [pscustomobject]@{ Pola = $k[0]; Nama = $k[2] } })
function Nama-Ramah($p) { $n = $NamaRamah | Where-Object { $p -clike $_.Pola } | Select-Object -First 1; if ($n) { $n.Nama } else { $p } }
filter Ramah {
    $t = "$_"
    if ($t -match '^mati\s+(\S+)$') { "  Dimatikan: $(Nama-Ramah $Matches[1])" }
    elseif ($t -match '^hidup\s+(\S+)$') { "  Dihidupkan lagi: $(Nama-Ramah $Matches[1])" }
    elseif ($t -match '^GAGAL\s+(\S+) :') { "  Dilewati (ditolak TV): $(Nama-Ramah $Matches[1])" }
    elseif ($t -match '^Rekaman azan di TV: .*gagal') { '  Sebagian rekaman azan tidak tersalin. Azan tetap berbunyi dengan suara bawaan aplikasi.' }
    elseif ($t -match '^Rekaman azan di TV: ') { '  Rekaman azan sudah disalin ke TV.' }
    elseif ($t -match '^(MATIKAN|LINDUNGI|LEWATI|TANYA)\s|^(Performing |Success$|Deleted \d+ rows|Cadangan tersimpan|Selesai\. Untuk menghidupkan)') { }
    else { $t }
}
