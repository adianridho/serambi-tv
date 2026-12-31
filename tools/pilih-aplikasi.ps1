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
$tawar = @(Baris 'pilihan.txt' | ForEach-Object { $k = $_ -split '\|', 4; [pscustomobject]@{ Pola = $k[0]; Gol = $k[1]; Nama = $k[2]; Guna = $k[3] } })
$alasan = @(Baris 'pertahankan.txt' | ForEach-Object { $i = $_.LastIndexOf('|'); $j = $_.LastIndexOf('|', $i - 1); [pscustomobject]@{ Pola = $_.Substring(0, $j); Nama = $_.Substring($j + 1, $i - $j - 1); Guna = $_.Substring($i + 1) } })

$pilih = @(); $tetap = @()
foreach ($p in ($hidup + $mati | Select-Object -Unique | Sort-Object)) {
    $t = $tawar | Where-Object { $p -clike $_.Pola } | Select-Object -First 1
    $aman = -not ($lindungi | Where-Object { $p -cmatch $_ })
    if ($t -and $aman) {
        $sudah = $hidup -cnotcontains $p
        $pilih += [pscustomobject]@{ Paket = $p; Gol = $t.Gol; Nama = $t.Nama; Guna = $t.Guna; Mati = $sudah; Centang = $sudah -or ($t.Gol -eq 'saran' -and -not $mati) }
    } elseif ($hidup -ccontains $p) {
        $a = $alasan | Where-Object { $p -cmatch $_.Pola } | Select-Object -First 1
        if ($a) { $n = $a.Nama; $g = $a.Guna } elseif ($sendiri -ccontains $p) { $n = 'Aplikasi yang Anda pasang'; $g = 'Hapus sendiri dari TV bila tidak dipakai.' } else { $n = 'Bagian sistem TV'; $g = 'Dibiarkan agar aman.' }
        $tetap += [pscustomobject]@{ Paket = $p; Nama = $n; Guna = $g }
    }
}
$tetap = @($tetap | Sort-Object @{ e = { $_.Nama -eq 'Bagian sistem TV' } }, Nama, Paket)
$judul = @{ saran = 'Disarankan dimatikan'; boleh = 'Boleh dimatikan, terserah Anda'; tonton = 'Aplikasi hiburan' }
if ($Cetak) {
    foreach ($g in 'saran', 'boleh', 'tonton') { "== $($judul[$g])"; $pilih | Where-Object Gol -eq $g | ForEach-Object { "$(if ($_.Centang) { '[x]' } else { '[ ]' }) $($_.Nama) | $($_.Paket)$(if ($_.Mati) { ' (sekarang mati)' })" } }
    "== Dipertahankan ($($tetap.Count))"; $tetap | ForEach-Object { "$($_.Nama) | $($_.Paket)" }
    return
}

Add-Type -AssemblyName System.Windows.Forms, System.Drawing
[Windows.Forms.Application]::EnableVisualStyles()
$f = New-Object Windows.Forms.Form -Property @{ Text = 'Serambi TV: aplikasi bawaan TV'; ClientSize = '900,620'; MinimumSize = '700,480'; StartPosition = 'CenterScreen'; Font = (New-Object Drawing.Font 'Segoe UI', 10); BackColor = 'White' }
$atas = New-Object Windows.Forms.Label -Property @{ Dock = 'Top'; Height = 62; Padding = '14,10,14,0'; Text = "Centang aplikasi yang ingin DIMATIKAN. Yang tidak dicentang tetap hidup.`nAplikasi hanya dimatikan, tidak dihapus, dan bisa dihidupkan lagi kapan saja dari jendela ini." }
$tab = New-Object Windows.Forms.TabControl -Property @{ Dock = 'Fill' }
$bawah = New-Object Windows.Forms.Panel -Property @{ Size = '900,60'; Dock = 'Bottom' }
function Tabel($centang) {
    $l = New-Object Windows.Forms.ListView -Property @{ Dock = 'Fill'; View = 'Details'; FullRowSelect = $true; CheckBoxes = $centang; ShowGroups = $centang; BorderStyle = 'None'; ShowItemToolTips = $true; HeaderStyle = 'Nonclickable' }
    $lebar = 220, 425, 225; $i = 0
    foreach ($k in 'Aplikasi', $(if ($centang) { 'Fungsi, dan akibat bila dimatikan' } else { 'Alasan dipertahankan' }), 'Nama paket') { $l.Columns.Add($k, $lebar[$i++]) | Out-Null }
    return $l
}
$l1 = Tabel $true; $l2 = Tabel $false
foreach ($g in 'saran', 'boleh', 'tonton') {
    $isi = @($pilih | Where-Object Gol -eq $g); if (-not $isi) { continue }
    $grup = New-Object Windows.Forms.ListViewGroup $judul[$g]; $l1.Groups.Add($grup) | Out-Null
    foreach ($x in $isi) {
        $b = New-Object Windows.Forms.ListViewItem ([string[]]@("$($x.Nama)$(if ($x.Mati) { ' (mati)' })", $x.Guna, $x.Paket)), $grup
        $b.Tag = $x; $b.Checked = $x.Centang; $b.ToolTipText = $x.Guna; $l1.Items.Add($b) | Out-Null
    }
}
foreach ($x in $tetap) { $l2.Items.Add((New-Object Windows.Forms.ListViewItem (, [string[]]@($x.Nama, $x.Guna, $x.Paket)))) | Out-Null }
$t1 = New-Object Windows.Forms.TabPage 'Pilih yang dimatikan'; $t1.Controls.Add($l1)
$t2 = New-Object Windows.Forms.TabPage "Dipertahankan ($($tetap.Count))"; $t2.Controls.Add($l2)
$tab.TabPages.AddRange(@($t1, $t2))
$ok = New-Object Windows.Forms.Button -Property @{ Size = '230,38'; Location = '656,11'; Anchor = 'Top,Right'; DialogResult = 'OK' }
$lewat = New-Object Windows.Forms.Button -Property @{ Size = '230,38'; Location = '416,11'; Anchor = 'Top,Right'; Text = 'Lewati, jangan ubah apa pun'; DialogResult = 'Cancel' }
$bawah.Controls.AddRange(@($ok, $lewat))
function Hitung { $ok.Text = "Terapkan ($(@($l1.CheckedItems).Count) dimatikan)" }
$l1.Add_ItemChecked({ Hitung })
$f.Controls.AddRange(@($tab, $bawah, $atas)); $f.CancelButton = $lewat
$f.Add_Shown({ Hitung; $f.Activate(); if ($Potret) {
    foreach ($n in 0, 1) { $tab.SelectedIndex = $n; [Windows.Forms.Application]::DoEvents(); Start-Sleep -Milliseconds 400; [Windows.Forms.Application]::DoEvents()
        $g = New-Object Drawing.Bitmap $f.Width, $f.Height; $f.DrawToBitmap($g, (New-Object Drawing.Rectangle 0, 0, $f.Width, $f.Height)); $g.Save("$Potret-$n.png") }
    $f.Close() } })
$jawab = $f.ShowDialog()
$matikan = @(); $hidupkan = @()
if ($jawab -eq 'OK') {
    foreach ($b in $l1.Items) { if ($b.Checked -and -not $b.Tag.Mati) { $matikan += $b.Tag.Paket } elseif (-not $b.Checked -and $b.Tag.Mati) { $hidupkan += $b.Tag.Paket } }
}
if ($Pilihan) { return [pscustomobject]@{ Matikan = $matikan; Hidupkan = $hidupkan } }
if ($jawab -ne 'OK') { 'Tidak ada yang diubah.'; return }
& "$PSScriptRoot\terapkan-pilihan.ps1" -Ip $Ip -Matikan $matikan -Hidupkan $hidupkan
