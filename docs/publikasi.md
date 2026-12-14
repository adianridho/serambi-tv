# Langkah terbit (dikerjakan bersama pemilik)

1. Email di riwayat commit diganti alamat noreply GitHub (sebelum push pertama).
2. Buat repo GitHub publik; isi `repo=pengguna/serambi-tv` di `alamat.properties`.
3. Siapkan penampung notif (`tools/notif/README.md`), isi `notif=`.
4. `gradlew assembleRelease`, salin `app/build/outputs/apk/release/app-release.apk` menjadi `serambi-tv.apk`, unggah ke rilis GitHub.
5. Cadangkan folder `kunci/`. Tanpa kunci ini pembaruan APK tidak bisa dipasang di atas versi lama.

Setiap rilis berikutnya: naikkan `versionCode` dan `versionName` di `app/build.gradle`, unggah APK, lalu isi
`versiKode`, `versiNama`, `apk`, `sha256` di `pembaruan/pembaruan.json`.
