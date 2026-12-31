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
    return [bool](@(Isi-Berkas $s) | Where-Object { $_ -like "*ukuran=$ukuran, letak=*" -and $_.EndsWith("letak=$letak") })
}
