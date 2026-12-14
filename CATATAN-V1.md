# Serambi TV versi 1.0 (14 Desember 2026)

## Isi
- Azan otomatis sesuai jadwal Bimas Islam, suara bisa dipilih per waktu salat, volume bisa diatur.
- Pengingat imsak dan ucapan berbuka saat Ramadan.
- Screensaver: jam, tanggal Masehi dan Hijriah, jadwal, hitung mundur salat dan momen Islam, foto masjid.
- Beranda (folder `beranda`): sapaan, jam, tanggal Masehi dan Hijriah.
- Remote web ber-PIN di `http://<IP-TV>:8787` (diaktifkan lewat Pengaturan azan, Remote HP).
- Debloat yang bisa dikembalikan (`tools/debloat.ps1`, `tools/restore.ps1`).

## Pasang
1. `.\gradlew.bat assembleDebug`, lalu `tools\install.ps1 -Ip <IP-TV>`.
2. Beranda: `cd beranda; .\gradlew.bat assembleRelease`, pasang APK-nya dengan `adb install -r`.
   Contoh setelan ada di `beranda/config.contoh.json`, ditaruh di
   `/sdcard/Android/data/id.serambi.tvhome/files/config.json`.
3. Suara azan sendiri: `tools\suara.ps1 -Ip <IP-TV> -Folder <folder mp3>`.

Di TV kantor juga diubah manual: format jam 24 (`settings put system time_12_24 24`) dan
screensaver setelah 5 menit (`settings put system screen_off_timeout 300000`). Nilai awalnya
kosong dan 900000. `uninstall.ps1` tidak mengembalikan keduanya.

## Keterbatasan
- Remote web tidak bisa menyalakan TV: saat standby TV lepas dari jaringan. Pakai tombol fisik.
- Remote web tidak terenkripsi (HTTP). Matikan bila tidak dipakai.
- Tombol arah, OK, ketik teks, dan Daya di remote web butuh debugging (ADB) menyala. Saat ADB
  dimatikan, remote tidak bisa dipakai sebagai pengganti remote (dicoba di TV, 14 Desember).
  Setelah ADB dinyalakan lagi, tombol arah kembali jalan tanpa izin ulang. Azan dan
  screensaver tidak bergantung pada ADB.
- Azan hanya berbunyi saat TV menyala.
- Tabel Hijriah Kemenag berlaku sampai awal 2028, setelah itu memakai Umm al-Qura.
- Layanan azan mati bila aplikasinya dihentikan paksa. Pengaturan azan menampilkan peringatan.

## Belum diuji
- Azan sesudah TV dicabut dari listrik atau dimulai ulang (azan Dzuhur 14 Desember sudah tepat waktu).
- Jeda dan lanjut tayangan saat azan (siaran langsung dan HDMI).
- Skrip pasang dan debloat baru (`install`, `debloat`, `uninstall`, `suara`, `latar`): baru diuji dengan adb tiruan.
- Ketik teks dari remote web ke kolom isian.
- Pengingat Ramadan pada bulannya.
- Video latar (belum terunduh; `video.ps1` belum punya versi Mac/Linux).

## Catatan bangun
- Pakai JDK 17 atau 21. JDK 25 (bawaan Android Studio terbaru) gagal saat `assembleRelease` Beranda.
- `uninstall` sekarang juga mengembalikan format jam dan waktu screensaver yang disimpan `install`.

## Belum dibuat
Mode Umum dan Masjid, jadwal Malaysia/Singapura/Brunei, layar bahasa Inggris/Melayu, dan publikasi ke GitHub.
Skrip lama `beranda/build-and-install.*` memanggil `tools/tv.py` yang tidak ada di repo.
