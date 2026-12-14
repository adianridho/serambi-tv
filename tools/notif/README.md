# Penampung notif pemasangan (Google Sheet + Apps Script)

Dikerjakan sekali oleh pemilik proyek.

1. Buat Google Sheet baru. Baris 1: `Tanggal | Merek | Tipe | Versi Android | Versi Aplikasi | Negara | Status`.
2. Ekstensi > Apps Script, ganti isinya dengan `Code.gs`, Simpan.
3. Terapkan > Deployment baru > Aplikasi web. Jalankan sebagai: **Saya**. Akses: **Siapa saja**. Izinkan.
4. Salin URL (`https://script.google.com/macros/s/.../exec`) ke `notif=` di `alamat.properties`.
5. Opsional: Pemicu > `ringkasanHarian`, berbasis waktu, setiap hari malam hari.

Lima pemasangan pertama tiap hari dikirim lewat email satu per satu; selebihnya masuk ringkasan. Maksimum 500 baris per hari.
URL ini terbuka, jadi isinya bisa dikirimi data palsu; anggap angkanya perkiraan.

Uji perubahan `Code.gs`: `node uji.js Code.gs`.
