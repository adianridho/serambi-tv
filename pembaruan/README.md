# pembaruan.json

Dibaca TV dari cabang `main` bersamaan dengan pembaruan jadwal (tiap 6 jam, saat internet ada).

- `versiKode`, `versiNama`, `apk`, `sha256`: rilis aplikasi. APK harus dari rilis repo ini; TV meminta persetujuan sebelum memasang.
- `hijriah`: koreksi tanggal Hijriah per negara (-2 sampai 2), misalnya `{"MY": -1}`. Diterapkan sekali saat angkanya berubah.
- `jadwal`: ralat jadwal per wilayah. Kunci = `NEGARA|wilayah` persis seperti di log `jadwal diperbarui`, isi = baris
  `tanggal,subuh,dzuhur,ashar,maghrib,isya[,imsak,terbit,dhuha]`.

```json
"jadwal": { "SG|Singapura": ["2027-01-01,05:44,13:10,16:34,19:10,20:25"] }
```
