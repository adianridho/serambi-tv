param([Parameter(Mandatory)][string]$Ip, [Parameter(Mandatory)][string]$Folder, [string]$Subuh = "Khusus Subuh")
$s = "${Ip}:5555"
$tujuan = "/sdcard/Android/data/id.serambitv.azan/files/adzan"
adb connect $s | Out-Null
adb -s $s shell mkdir -p "$tujuan/subuh"
foreach ($f in Get-ChildItem $Folder -File -Filter *.mp3) { adb -s $s push $f.FullName "$tujuan/$($f.Name)" | Out-Null }
$dirSubuh = Join-Path $Folder $Subuh
if (Test-Path $dirSubuh) {
    foreach ($f in Get-ChildItem $dirSubuh -File -Filter *.mp3) { adb -s $s push $f.FullName "$tujuan/subuh/$($f.Name)" | Out-Null }
}
"Umum : $(@(adb -s $s shell ls $tujuan | Select-String '\.mp3').Count)"
"Subuh: $(@(adb -s $s shell ls "$tujuan/subuh" | Select-String '\.mp3').Count)"
