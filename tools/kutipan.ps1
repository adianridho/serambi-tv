# Membuat ulang app/src/main/assets/kutipan.json dari QuranEnc.com dan HadeethEnc.com.
# Teks disalin apa adanya (syarat kedua sumber: tidak boleh diubah).
$ErrorActionPreference = 'Stop'
$w = New-Object Net.WebClient
$w.Encoding = [Text.Encoding]::UTF8
function ambil($u) { $w.DownloadString($u) | ConvertFrom-Json }
$titik = [char]0x00B7
$ayat = @{
    id = 'indonesian_affairs', 'QS', 'Terjemahan Kemenag', @('2:43', '2:110', '2:153', '13:28', '14:7', '16:90', '20:14', '49:10', '62:9', '62:10')
    en = 'english_rwwad', 'Quran', 'Rowwad Translation Center', @('2:45', '2:110', '13:28', '14:7', '20:14', '33:56', '49:10', '62:9', '62:10', '94:6')
}
$hadis = '3591', '3716', '4709', '4308', '4559', '4717', '3706'
# Syarat tampil dari IslamHouse: nama terjemahan, versi, dan "Sumber: ..." di layar.
$label = @{ id = 'Sumber'; ms = 'Sumber'; en = 'Source' }
$versi = @{}
(ambil 'https://quranenc.com/api/v1/translations/list').translations | ForEach-Object { $versi[$_.key] = $_.version }
$out = [ordered]@{ diambil = (Get-Date -Format 'yyyy-MM-dd') }
foreach ($bahasa in 'id', 'ms', 'en') {
    $daftar = @()
    if ($ayat[$bahasa]) {
        $kunci, $nama, $terjemahan, $refs = $ayat[$bahasa]
        foreach ($r in $refs) {
            $s, $a = $r.Split(':')
            $x = (ambil "https://quranenc.com/api/v1/translation/aya/$kunci/$s/$a").result
            if ($x.footnotes) { throw "$bahasa $r bercatatan kaki, pilih ayat lain" }
            $daftar += [ordered]@{ sumber = "$nama $r $titik $terjemahan v$($versi[$kunci]) $titik $($label[$bahasa]): QuranEnc.com"; isi = $x.translation.Trim() }
        }
    }
    foreach ($n in $hadis) {
        $x = ambil "https://hadeethenc.com/api/v1/hadeeths/one/?language=$bahasa&id=$n"
        # Label perawi Melayu dari sumbernya berhuruf Arab; dipakai label Latin (sama dengan Indonesia).
        $perawi = if ($bahasa -eq 'ms') { (ambil "https://hadeethenc.com/api/v1/hadeeths/one/?language=id&id=$n").attribution } else { $x.attribution }
        $daftar += [ordered]@{ sumber = "$perawi $titik $($label[$bahasa]): HadeethEnc.com #$n"; isi = $x.hadeeth.Trim() }
    }
    $out[$bahasa] = $daftar
}
$tujuan = Join-Path $PSScriptRoot '..\app\src\main\assets\kutipan.json'
[IO.File]::WriteAllText($tujuan, ($out | ConvertTo-Json -Depth 5), (New-Object Text.UTF8Encoding $false))
"Tersimpan: $tujuan"