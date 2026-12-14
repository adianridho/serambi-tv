# Rencana 5: persiapan publikasi

> executing-plans. Spec: claude/bahan-publikasi.md, claude/kekurangan-sebelum-publish.md, claude/keputusan-pembaruan-dan-notif.md.

## Global Constraints
- Tidak ada push, pembuatan repo GitHub, atau perubahan riwayat commit tanpa izin.
- Jangan terhubung ke TV.
- Notif hanya enam data: merek, tipe, versi Android, versi aplikasi, negara, status. Hanya bila pengguna setuju.
- Rekaman azan unduhan: folder sendiri, sumber dicantumkan, bukan MIT, email penghapusan adian.ridho@gmail.com.
- Ucapan ElevenLabs tidak masuk repo.
- Pembaruan ditarik TV dari GitHub; APK dipasang hanya setelah pengguna setuju di TV.
- Tanpa alamat repo/notif yang diisi, kedua fitur itu mati.

## Review Focus
- Berkas pulihkan yang diubah orang: tidak boleh menjalankan perintah lain.
- Berkas pembaruan rusak atau jadwal kacau: diabaikan.
- APK dengan sidik SHA-256 tidak cocok: tidak dipasang.
- Penerima notif: kolom di luar enam data ditolak, tidak bisa disisipi rumus.

## Tugas
1. Pulihkan dari TV (Pulihkan, AdbLink.jalankan, baris, skrip mengirim catatan).
2. Pembaruan dari GitHub (Pembaruan, baris, pemasang APK).
3. Notif pemasangan (Telemetri, Apps Script).
4. Rekaman azan bawaan pemasang.
5. APK rilis bertanda tangan, README bergambar, SKILL.md, .gitattributes.
