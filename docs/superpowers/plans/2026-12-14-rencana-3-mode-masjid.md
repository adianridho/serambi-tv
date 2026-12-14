# Rencana 3: mode Masjid dan halaman data di HP

> executing-plans, satu pemeriksaan terpisah di akhir. Spec: claude/rancangan-mode-masjid.md dan kanvas desain baris Masjid.

## Global Constraints
- Jangan terhubung ke TV. Tidak ada push.
- Bawaan: azan 5 menit; iqomah 10 (Maghrib 7); mode salat 15; Jumat 45; kas/infak ganti tiap 20 detik.
- Kas dan infak bisa ditayangkan atau tidak (bawaan tidak). Tidak tampil saat azan, iqomah, salat, khutbah.
- Halaman data HP ber-PIN, Wi-Fi yang sama, tidak bergantung pada ADB. Tombol remote tetap hanya bila Remote HP dinyalakan.
- Tidak ada nama orang bawaan di layar.

## Review Focus
- Data dari HP rusak atau terlalu besar: ditolak, TV tidak crash, data lama utuh.
- Tanpa token tidak boleh membaca, mengubah, atau mengunggah.
- Jadwal kosong: layar masjid tetap tampil.
- Lewat tengah malam (Isya panjang) dan hari Jumat.
- Teks sangat panjang dari pengurus tidak merusak tata letak.

## Tugas
1. MasjidJadwal (fase azan/iqomah/salat/khutbah, giliran layar). Tes: MasjidJadwalTest.
2. MasjidData (JSON, saldo, format uang, batas). Tes: MasjidDataTest.
3. Endpoint /masjid di RemoteServer. Tes: RemoteTest.
4. MasjidActivity (utama, hitung mundur, salat, Jumat, kas, infak) dan pemicu di WatchService.
5. Baris pengaturan Masjid, pilihan mode, teks tiga bahasa, halaman HP.
