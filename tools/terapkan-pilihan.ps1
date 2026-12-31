# Menerapkan hasil pilih-aplikasi.ps1: hidupkan yang batal dipilih, matikan yang dicentang.
param([Parameter(Mandatory)][string]$Ip, [string[]]$Matikan = @(), [string[]]$Hidupkan = @())
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
$s = "${Ip}:5555"
$catatan = Join-Path $PSScriptRoot "dimatikan-$Ip.txt"
if ($Hidupkan) {
    $sudah = @()
    foreach ($p in $Hidupkan) {
        $h = "$(adb -s $s shell pm enable $p 2>&1)"
        if ($h -match 'enabled') { $sudah += $p; "hidup   $p" } else { "GAGAL   $p : $h" }
    }
    $sisa = @(Get-Content $catatan | ForEach-Object { $_.Trim() } | Where-Object { $_ -and $sudah -cnotcontains $_ })
    if ($sisa) { Set-Content $catatan $sisa -Encoding ascii } else { Remove-Item $catatan }
}
if ($Matikan) {
    $daftar = Join-Path $env:TEMP "serambi-pilihan-$Ip.txt"
    Set-Content $daftar $Matikan -Encoding ascii
    # Semuanya dicentang pemilik TV sendiri, jadi paket bertanda TANYA ikut disetujui.
    try { & "$PSScriptRoot\debloat.ps1" -Ip $Ip -Daftar $daftar -Ikut $Matikan -Terapkan } finally { Remove-Item $daftar -ErrorAction SilentlyContinue }
} else { & "$PSScriptRoot\catat.ps1" -Ip $Ip }
"Selesai: $(@($Matikan).Count) dimatikan, $(@($Hidupkan).Count) dihidupkan lagi."
