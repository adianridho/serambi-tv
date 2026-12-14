# Rencana 2: layar Umum/Muslim, latar slideshow, imsak/berbuka, pengingat

> Dikerjakan dengan superpowers:executing-plans (dikerjakan sendiri, satu pemeriksaan terpisah di akhir).

**Spec:** kanvas desain RA1aGmb6CBSgA7i2s8qBB7 dan keputusan pemilik di claude/kekurangan-sebelum-publish.md.

## Global Constraints
- Jangan terhubung ke TV. Tidak ada push.
- Latar mode Umum: pemandangan atau album. Mode Muslim/Masjid: pemandangan, masjid, atau album. Slideshow, nama pembuat tampil.
- Ganti foto bawaan 30 detik. Pengingat bawaan 5 menit, pojok kanan atas, bisa dimatikan.
- Tanda imsak dan berbuka: bel (bawaan) atau sirene, lalu ucapan sesuai bahasa; bisa dibisukan.
- Kartu imsak/berbuka saat Ramadan tidak lebih besar dari kartu salat.
- Ucapan ElevenLabs tidak boleh masuk git (app/src/privat diabaikan git).
- Merlion tidak dipakai (merek dagang).

## Review Focus
- Album kosong atau foto rusak: screensaver tetap jalan.
- Jadwal belum terunduh: tidak ada pengingat palsu, beranda tidak crash.
- Pengingat tidak berulang dalam menit yang sama dan tidak tampil bila TV mati.
- Aplikasi kategori tidak terpasang: ubin memberi tahu, tidak crash.

## Tugas
1. Latar: kategori per mode, pilihan tersimpan lama ("foto") dipetakan, urutan slide. Tes: LatarTest.
2. Pengingat: kapan pengingat salat, imsak, berbuka jatuh tempo. Tes: PengingatTest.
3. Aset foto + kredit, screensaver baru (kartu lengkung, tulisan Arab, Ramadan).
4. Pengingat di layar (overlay) dan suara bel/sirene + ucapan.
5. Beranda Umum/Muslim: jam, tanggal, ubin, Input/Wi-Fi/Setelan.
6. Baris pengaturan baru: pengingat, tanda, ucapan, ganti foto.
