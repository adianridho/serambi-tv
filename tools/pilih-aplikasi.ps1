# Jendela pilihan: aplikasi bawaan TV mana yang dimatikan, dan mana yang dipertahankan.
#   .\tools\pilih-aplikasi.ps1 -Ip 192.168.1.50            pilih lalu langsung diterapkan
#   .\tools\pilih-aplikasi.ps1 -Ip 192.168.1.50 -Cetak     hanya menulis daftarnya
#   -Pilihan : kembalikan pilihannya saja (dipakai pemasang sebelum aplikasi terpasang)
param([Parameter(Mandatory)][string]$Ip, [switch]$Cetak, [switch]$Pilihan, [string]$Potret)
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
$s = "${Ip}:5555"
$catatan = Join-Path $PSScriptRoot "dimatikan-$Ip.txt"
function Baris($nama) { @(Get-Content (Join-Path $PSScriptRoot "debloat\$nama") | Where-Object { $_ -and $_ -notmatch '^\s*#' }) }
function Paket($pilih) { @((adb -s $s shell pm list packages $pilih) | ForEach-Object { "$_".Trim() -replace '^package:', '' } | Where-Object { $_ -match '\.|^android$' }) }

adb connect $s | Out-Null
. "$PSScriptRoot\berkas.ps1"
Ambil-Catatan $s $Ip
$hidup = @(Paket '-e'); $sendiri = @(Paket '-3')
if ($hidup.Count -lt 5) { throw 'Tidak bisa membaca daftar aplikasi dari TV. Tidak ada yang diubah.' }
$mati = @(if (Test-Path $catatan) { Get-Content $catatan | ForEach-Object { $_.Trim() } | Where-Object { $_ } })
$lindungi = Baris 'lindungi.txt'
$tawar = @(Baris 'pilihan.txt' | ForEach-Object { $k = $_ -split '\|', 5; [pscustomobject]@{ Pola = $k[0]; Gol = $k[1]; Nama = $k[2]; Guna = $k[3]; Saran = $k[4] } })
$alasan = @(Baris 'pertahankan.txt' | ForEach-Object { $i = $_.LastIndexOf('|'); $j = $_.LastIndexOf('|', $i - 1); [pscustomobject]@{ Pola = $_.Substring(0, $j); Nama = $_.Substring($j + 1, $i - $j - 1); Guna = $_.Substring($i + 1) } })

$pilih = @(); $tetap = [ordered]@{}; $akhir = 'Bagian dalam TV'
foreach ($a in $alasan) { if (-not $tetap.Contains($a.Nama)) { $tetap[$a.Nama] = [pscustomobject]@{ Nama = $a.Nama; Guna = $a.Guna; Paket = @() } } }
$tetap['Aplikasi yang Anda pasang sendiri'] = [pscustomobject]@{ Nama = 'Aplikasi yang Anda pasang sendiri'; Guna = 'Bisa Anda hapus sendiri dari TV.'; Paket = @() }
$tetap[$akhir] = [pscustomobject]@{ Nama = $akhir; Guna = 'TV bisa bermasalah tanpa ini.'; Paket = @() }
foreach ($p in ($hidup + $mati | Select-Object -Unique | Sort-Object)) {
    $t = $tawar | Where-Object { $p -clike $_.Pola } | Select-Object -First 1
    $aman = -not ($lindungi | Where-Object { $p -cmatch $_ })
    if ($t -and $aman) {
        $sudah = $hidup -cnotcontains $p
        $pilih += [pscustomobject]@{ Paket = $p; Gol = $t.Gol; Nama = $t.Nama; Guna = $t.Guna; Saran = $t.Saran; Mati = $sudah }
    } elseif ($hidup -ccontains $p) {
        $a = $alasan | Where-Object { $p -cmatch $_.Pola } | Select-Object -First 1
        $n = if ($a) { $a.Nama } elseif ($sendiri -ccontains $p) { 'Aplikasi yang Anda pasang sendiri' } else { $akhir }
        $tetap[$n].Paket += $p
    }
}
$tetap = @($tetap.Values | Where-Object { $_.Paket })
$judul = [ordered]@{ matikan = 'Kami sarankan dimatikan'; pilih = 'Matikan hanya bila tidak Anda pakai'; biarkan = 'Sebaiknya dibiarkan hidup' }
$saran = @($pilih | Where-Object { $_.Gol -eq 'matikan' -and -not $_.Mati })
if ($Cetak) {
    foreach ($g in $judul.Keys) { "== $($judul[$g])"; $pilih | Where-Object Gol -eq $g | ForEach-Object { "$(if ($_.Mati) { '[mati] ' })$($_.Nama) | $($_.Saran) | $($_.Paket)" } }
    '== Tidak disentuh'; $tetap | ForEach-Object { "$($_.Nama) ($($_.Paket.Count)) | $($_.Guna)" }
    return
}

Add-Type -AssemblyName System.Windows.Forms, System.Drawing
[Windows.Forms.Application]::EnableVisualStyles()
function Huruf($ukuran, $gaya = 'Regular') { New-Object Drawing.Font 'Segoe UI', $ukuran, ([Drawing.FontStyle]$gaya) }
function Warna($r, $g, $b) { [Drawing.Color]::FromArgb($r, $g, $b) }
$hijau = Warna 15 42 34; $emas = Warna 217 180 106; $krem = Warna 251 249 242; $abu = Warna 95 105 100
$f = New-Object Windows.Forms.Form -Property @{ Text = 'Serambi TV'; ClientSize = '920,640'; MinimumSize = '780,560'; StartPosition = 'CenterScreen'; Font = (Huruf 10.5); BackColor = $krem }
$kepala = New-Object Windows.Forms.Label -Property @{ Dock = 'Top'; Height = 64; BackColor = $hijau; ForeColor = $emas; Font = (Huruf 17 'Bold'); TextAlign = 'MiddleLeft'; Padding = '24,0,0,0'; Text = 'Rapikan aplikasi bawaan TV' }
function Tombol($teks, $utama) {
    $b = New-Object Windows.Forms.Button -Property @{ Text = $teks; FlatStyle = 'Flat'; Font = (Huruf 11 'Bold'); Cursor = 'Hand'; UseMnemonic = $false; BackColor = $(if ($utama) { $hijau } else { [Drawing.Color]::White }); ForeColor = $(if ($utama) { [Drawing.Color]::White } else { $hijau }) }
    $b.FlatAppearance.BorderColor = $hijau; return $b
}

# --- Halaman 1: tiga pilihan sederhana
$h1 = New-Object Windows.Forms.Panel -Property @{ Size = '920,576'; Dock = 'Fill' }
function Tulisan($induk, $teks, $y, $tinggi, $warna, $huruf) { $induk.Controls.Add((New-Object Windows.Forms.Label -Property @{ Text = $teks; Location = "60,$y"; Size = "800,$tinggi"; ForeColor = $warna; Font = $huruf; Anchor = 'Top,Left,Right'; UseMnemonic = $false })) }
$sudahMati = @($pilih | Where-Object Mati).Count
Tulisan $h1 $(if ($saran) { "Di TV Anda ada $($saran.Count) aplikasi yang biasanya tidak berguna, seperti pengirim laporan dan promosi. Mau dimatikan? Aplikasi tidak dihapus dan bisa dihidupkan lagi kapan saja." } else { 'Aplikasi yang kami sarankan sudah dimatikan semua. Anda masih bisa mengubah pilihan di bawah.' }) 24 52 $hijau (Huruf 11.5)
$b1 = Tombol 'Pakai saran kami (paling mudah)' $true; $b2 = Tombol 'Saya mau pilih sendiri' $false; $b3 = Tombol $(if ($sudahMati) { 'Tidak ada yang diubah' } else { 'Jangan matikan apa pun' }) $false
$daftarNama = ($saran | ForEach-Object { $_.Nama }) -join ', '
$y = 96
foreach ($x in @(@($b1, "Yang dimatikan: $daftarNama.", 58), @($b2, 'Lihat daftarnya satu per satu. Setiap aplikasi ada penjelasan dan sarannya.', 30), @($b3, $(if ($sudahMati) { 'Pilihan Anda yang lama tetap berlaku.' } else { 'Lewati langkah ini. Serambi TV tetap berfungsi penuh.' }), 30))) {
    if ($x[0] -eq $b1 -and -not $saran) { continue }
    $x[0].Location = "60,$y"; $x[0].Size = '800,54'; $x[0].Anchor = 'Top,Left,Right'; $h1.Controls.Add($x[0])
    Tulisan $h1 $x[1] ($y + 60) $x[2] $abu (Huruf 10); $y += 60 + $x[2] + 22
}
Tulisan $h1 "Tenang: YouTube, Netflix, remote, Wi-Fi, HDMI, dan pengaturan TV tidak disentuh kecuali Anda sendiri yang mencentangnya di `"pilih sendiri`"." ($y + 4) 48 $hijau (Huruf 10)

# --- Halaman 2: daftar lengkap
$h2 = New-Object Windows.Forms.Panel -Property @{ Size = '920,576'; Dock = 'Fill'; Visible = $false }
$petunjuk = New-Object Windows.Forms.Label -Property @{ Dock = 'Top'; Height = 44; Padding = '14,12,14,0'; ForeColor = $hijau; Text = 'Centang = dimatikan.  Tidak dicentang = tetap hidup.  Kalau ragu, ikuti kolom "Saran kami".' }
$tab = New-Object Windows.Forms.TabControl -Property @{ Dock = 'Fill' }
$bawah = New-Object Windows.Forms.Panel -Property @{ Size = '920,66'; Dock = 'Bottom' }
function Tabel($centang, $kolom, $lebar) {
    $l = New-Object Windows.Forms.ListView -Property @{ Dock = 'Fill'; View = 'Details'; FullRowSelect = $true; CheckBoxes = $centang; ShowGroups = $centang; BorderStyle = 'None'; ShowItemToolTips = $true; HeaderStyle = 'Nonclickable' }
    # Baris dibuat lebih tinggi supaya mudah dibaca dan diklik.
    if (-not $centang) { $l.SmallImageList = New-Object Windows.Forms.ImageList -Property @{ ImageSize = '1,26' } }
    for ($i = 0; $i -lt $kolom.Count; $i++) { $l.Columns.Add($kolom[$i], $lebar[$i]) | Out-Null }
    return $l
}
$l1 = Tabel $true @('Aplikasi', 'Gunanya', 'Saran kami') @(290, 300, 290)
$warnaSaran = @{ matikan = (Warna 176 58 46); pilih = (Warna 140 100 20); biarkan = (Warna 30 120 70) }
foreach ($g in $judul.Keys) {
    $isi = @($pilih | Where-Object Gol -eq $g); if (-not $isi) { continue }
    $grup = New-Object Windows.Forms.ListViewGroup $judul[$g]; $l1.Groups.Add($grup) | Out-Null
    foreach ($x in $isi) {
        $b = New-Object Windows.Forms.ListViewItem ([string[]]@($x.Nama, $x.Guna, $x.Saran)), $grup
        $b.UseItemStyleForSubItems = $false; $b.SubItems[2].ForeColor = $warnaSaran[$g]
        $b.Tag = $x; $b.Checked = $x.Mati -or $g -eq 'matikan'; $b.ToolTipText = "$($x.Nama)`n$($x.Guna)`n$($x.Saran)`nNama di sistem: $($x.Paket)"; $l1.Items.Add($b) | Out-Null
    }
}
$l2 = Tabel $false @('Bagian TV', 'Mengapa tidak disentuh') @(380, 480)
foreach ($x in $tetap) { $b = New-Object Windows.Forms.ListViewItem (, [string[]]@($x.Nama, $x.Guna)); $b.ToolTipText = "$($x.Paket.Count) bagian"; $l2.Items.Add($b) | Out-Null }
$t1 = New-Object Windows.Forms.TabPage '  Pilih yang dimatikan  '; $t1.Controls.Add($l1)
$t2 = New-Object Windows.Forms.TabPage '  Yang tidak disentuh  '; $t2.Controls.Add($l2)
$tab.TabPages.AddRange(@($t1, $t2))
$balik = Tombol 'Kembali' $false; $balik.SetBounds(14, 12, 130, 42)
$ok = Tombol '' $true; $ok.SetBounds(596, 12, 310, 42); $ok.Anchor = 'Top,Right'
$bawah.Controls.AddRange(@($balik, $ok))
$h2.Controls.AddRange(@($tab, $bawah, $petunjuk))

function Ubahan {
    $m = @(); $h = @()
    foreach ($b in $l1.Items) { if ($b.Checked -and -not $b.Tag.Mati) { $m += $b.Tag } elseif (-not $b.Checked -and $b.Tag.Mati) { $h += $b.Tag } }
    return @{ Matikan = $m; Hidupkan = $h }
}
function Hitung {
    $u = Ubahan; $k = @()
    if ($u.Matikan.Count) { $k += "matikan $($u.Matikan.Count)" }; if ($u.Hidupkan.Count) { $k += "hidupkan $($u.Hidupkan.Count)" }
    $ok.Text = if ($k) { "Simpan: $($k -join ', ')" } else { 'Simpan tanpa perubahan' }
}
$script:hasil = $null
$b1.Add_Click({ $script:hasil = @{ Matikan = $saran; Hidupkan = @() }; $f.DialogResult = 'OK' })
$b2.Add_Click({ $h1.Visible = $false; $h2.Visible = $true; $kepala.Text = 'Pilih sendiri'; Hitung })
$b3.Add_Click({ $f.DialogResult = 'Cancel' })
$balik.Add_Click({ $h2.Visible = $false; $h1.Visible = $true; $kepala.Text = 'Rapikan aplikasi bawaan TV' })
$l1.Add_ItemChecked({ Hitung })
$ok.Add_Click({
    $u = Ubahan
    # Yang sebaiknya dibiarkan ditanyakan sekali lagi, karena biasanya masih dipakai.
    $ragu = @($u.Matikan | Where-Object Gol -eq 'biarkan')
    if ($ragu) {
        $pesan = "Anda mematikan aplikasi yang biasanya masih dipakai:`n`n" + (($ragu | ForEach-Object { "- $($_.Nama)" }) -join "`n") + "`n`nTetap matikan?"
        if ([Windows.Forms.MessageBox]::Show($f, $pesan, 'Yakin?', 'YesNo', 'Warning', 'Button2') -ne 'Yes') { return }
    }
    $script:hasil = $u; $f.DialogResult = 'OK'
})
$f.Controls.AddRange(@($h1, $h2, $kepala))
function Potret-Layar($n) { [Windows.Forms.Application]::DoEvents(); Start-Sleep -Milliseconds 400; [Windows.Forms.Application]::DoEvents(); $g = New-Object Drawing.Bitmap $f.Width, $f.Height; $f.DrawToBitmap($g, (New-Object Drawing.Rectangle 0, 0, $f.Width, $f.Height)); $g.Save("$Potret-$n.png") }
$f.Add_Shown({ $f.TopMost = $true; $f.Activate(); $f.TopMost = $false; if ($Potret) {
    Potret-Layar 0; $b2.PerformClick(); Potret-Layar 1; $tab.SelectedIndex = 1; Potret-Layar 2; $script:hasil = Ubahan
    $f.Close() } })
$jawab = $f.ShowDialog()
$matikan = @(); $hidupkan = @()
if ($jawab -eq 'OK' -and $script:hasil) { $matikan = @($script:hasil.Matikan | ForEach-Object { $_.Paket }); $hidupkan = @($script:hasil.Hidupkan | ForEach-Object { $_.Paket }) }
if ($Pilihan) { return [pscustomobject]@{ Matikan = $matikan; Hidupkan = $hidupkan } }
if (-not $matikan -and -not $hidupkan) { 'Tidak ada yang diubah.'; return }
& "$PSScriptRoot\terapkan-pilihan.ps1" -Ip $Ip -Matikan $matikan -Hidupkan $hidupkan
