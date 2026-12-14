# Rencana 4: jadwal Malaysia, Singapura, Brunei

> executing-plans. Spec: claude/bahan-publikasi.md dan keputusan diskusi (jadwal resmi pemerintah, akurasi utama).

## Global Constraints
- Sumber resmi saja: Bimas Islam (ID), JAKIM e-solat (MY), MUIS di data.gov.sg (SG), MORA (BN; Tutong +1 menit, Belait +3).
- Tidak mengarang waktu: MUIS tidak memberi imsak, jadi Singapura tanpa imsak.
- Jadwal wilayah lama tidak boleh dipakai setelah wilayah atau negara diganti.

## Review Focus
- Salah ketik pada data resmi (contoh Brunei 14 Des 2026 Zohor 12.06): dibetulkan dari hari tetangga.
- Tahun berikutnya belum terbit: tidak crash, layar menyatakan jadwal belum ada.
- Jam 12 jam milik Brunei diubah ke 24 jam dengan benar.

## Tugas
1. SumberJadwal (parser tiga negara, pembetulan). Tes: SumberJadwalTest.
2. Negara (zona, label, tanda wilayah). Tes: NegaraTest.
3. Updater, baris Negara dan Kota, teks sumber.
