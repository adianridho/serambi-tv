param([Parameter(Mandatory)][string]$Ip, [string]$Bawaan = "com.google.android.tvlauncher")
$s = "${Ip}:5555"
adb connect $s | Out-Null
function depan { "$(adb -s $s shell dumpsys activity activities | Select-String 'mResumedActivity' | Select-Object -First 1)" }

# Menu baru harus terbukti bisa tampil sebelum menu bawaan dimatikan.
adb -s $s shell am start -n id.serambitv.azan/.HomeActivity | Out-Null
Start-Sleep 3
if ((depan) -notmatch 'serambitv.azan/.HomeActivity') { "Menu Serambi TV gagal tampil. Menu bawaan tidak diubah."; return }

adb -s $s shell pm disable-user --user 0 $Bawaan | Out-Null
adb -s $s shell input keyevent HOME
Start-Sleep 3
if ((depan) -notmatch 'serambitv.azan/.HomeActivity') {
    adb -s $s shell pm enable $Bawaan | Out-Null
    "Tombol Home tidak membuka Serambi TV. Menu bawaan dihidupkan lagi."; return
}
Add-Content (Join-Path $PSScriptRoot "dimatikan-$Ip.txt") $Bawaan -Encoding ascii
"Menu utama sekarang Serambi TV. Kembalikan dengan tools\restore.ps1."
