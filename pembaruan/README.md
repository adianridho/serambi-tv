# pembaruan.json

Dibaca TV dari cabang `main` bersamaan dengan pembaruan jadwal (tiap 6 jam, saat internet ada).

- `versiKode`, `versiNama`, `apk`, `sha256`: rilis aplikasi. APK harus dari rilis repo ini; TV meminta persetujuan sebelum memasang.
- `bulan`: tanggal 1 bulan Hijriah yang diumumkan (sidang isbat, ikhbar NU), per lembaga: `ID` (pemerintah Indonesia),
  `NU`, `MD` (Muhammadiyah), `MY`, `SG`, `BN`. Misalnya `{"ID": {"1448-09": "2027-02-08"}}` (09 = Ramadan, 10 = Syawal,
  12 = Zulhijah). Yang meleset lebih dari 3 hari dari kalender diabaikan TV.
- `hijriah`: geser darurat -2 sampai 2 hari, kunci lembaga yang sama. Diterapkan sekali saat angkanya berubah.
  Utamakan `bulan`.
- `jadwal`: ralat jadwal per wilayah. Kunci = `NEGARA|wilayah` persis seperti di log `jadwal diperbarui`, isi = baris
  `tanggal,subuh,dzuhur,ashar,maghrib,isya[,imsak,terbit,dhuha]`.

```json
"jadwal": { "SG|Singapura": ["2027-01-01,05:44,13:10,16:34,19:10,20:25"] }
```

Tiap tahun, tabel Kemenag, KHGT Muhammadiyah, dan takwim MUIS di `Kalender.java` perlu ditambah (kini sampai 1449 H).
