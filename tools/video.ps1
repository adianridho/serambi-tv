# Unduh video latar CC0 dari Wikimedia Commons, lalu kirim ke TV. Video tidak ikut di repo karena besar.
param([Parameter(Mandatory)][string]$Ip)
# adb dari Android SDK bila belum ada di PATH.
if (-not (Get-Command adb -ErrorAction SilentlyContinue)) { $env:Path += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools" }
$ErrorActionPreference = "Stop"
$ProgressPreference = "SilentlyContinue"
$s = "${Ip}:5555"
$h = @{ "User-Agent" = "SerambiTV/0.1 (personal project)" }
$video = [ordered]@{
    api      = "File:Fire " + [char]0x0622 + [char]0x062A + [char]0x0634 + " 05.ogv"
    air      = "File:Minnehaha Falls, Minneapolis.webm"
    akuarium = "File:Ozeaneum Stralsund 2019-04 002.webm"
}
$lokal = Join-Path $env:TEMP "serambitv-video"
New-Item -ItemType Directory -Force $lokal | Out-Null
$tujuan = "/sdcard/Android/data/id.serambitv.azan/files/video"
adb connect $s | Out-Null
adb -s $s shell mkdir -p $tujuan
foreach ($nama in $video.Keys) {
    Start-Sleep 20  # Wikimedia membatasi permintaan beruntun
    $q = "https://commons.wikimedia.org/w/api.php?action=query&format=json&prop=videoinfo&viprop=url|derivatives&titles=" + [uri]::EscapeDataString($video[$nama])
    $info = (Invoke-RestMethod $q -Headers $h).query.pages.PSObject.Properties.Value.videoinfo[0]
    $url = ($info.derivatives | Where-Object { $_.src -match "1080p\.vp9\.webm" } | Select-Object -First 1).src
    if (-not $url) { $url = $info.url }
    $file = Join-Path $lokal "$nama.webm"
    if (-not (Test-Path $file)) {
        Invoke-WebRequest $url -Headers $h -OutFile "$file.unduh" -UseBasicParsing
        Move-Item "$file.unduh" $file
    }
    adb -s $s push $file "$tujuan/$nama.webm" | Out-Null
    "$nama  $([Math]::Round((Get-Item $file).Length / 1MB)) MB"
}