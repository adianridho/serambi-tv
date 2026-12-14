/**
 * Penampung notif pemasangan Serambi TV. Tempel di Google Sheet: Ekstensi > Apps Script,
 * lalu Terapkan > Aplikasi web (jalankan sebagai: saya, akses: siapa saja).
 * Hanya enam data ini yang diterima; selain itu ditolak.
 */
var KOLOM = ['merek', 'tipe', 'android', 'aplikasi', 'negara', 'status'];
var NEGARA = ['Indonesia', 'Malaysia', 'Singapura', 'Brunei', 'Lainnya'];
var EMAIL_SATUAN = 5;
var BATAS_HARIAN = 500;

function doPost(e) {
  var data = baca(e);
  if (!data) return ContentService.createTextOutput('ditolak');
  var kunci = LockService.getScriptLock();
  kunci.waitLock(10000);
  try {
    var lembar = SpreadsheetApp.getActiveSpreadsheet().getSheets()[0];
    var sudah = hariIni(lembar);
    if (sudah >= BATAS_HARIAN) return ContentService.createTextOutput('penuh');
    lembar.appendRow([new Date()].concat(data));
    if (sudah < EMAIL_SATUAN) kirimEmail('pemasangan baru', KOLOM.join(' | ') + '\n' + data.join(' | '));
  } finally {
    kunci.releaseLock();
  }
  return ContentService.createTextOutput('ok');
}

/** Pasang pemicu waktu harian untuk fungsi ini bila ingin ringkasan saat ramai. */
function ringkasanHarian() {
  var jumlah = hariIni(SpreadsheetApp.getActiveSpreadsheet().getSheets()[0]);
  if (jumlah > EMAIL_SATUAN) kirimEmail('ringkasan harian', 'Pemasangan hari ini: ' + jumlah);
}

function baca(e) {
  var o;
  try { o = JSON.parse(e.postData.contents); } catch (x) { return null; }
  if (!o || typeof o !== 'object' || Object.keys(o).length !== KOLOM.length) return null;
  var data = [];
  for (var i = 0; i < KOLOM.length; i++) {
    var v = o[KOLOM[i]];
    // Huruf pertama harus huruf atau angka, supaya tidak dibaca sebagai rumus.
    if (typeof v !== 'string' || !/^[A-Za-z0-9][A-Za-z0-9 ._()\/-]{0,39}$/.test(v)) return null;
    data.push(v);
  }
  if (NEGARA.indexOf(data[4]) < 0 || (data[5] !== 'berhasil' && data[5] !== 'gagal')) return null;
  return data;
}

// Baris terbaru ada di bawah; cukup periksa sebanyak batas harian.
function hariIni(lembar) {
  var akhir = lembar.getLastRow();
  if (!akhir) return 0;
  var awal = Math.max(1, akhir - BATAS_HARIAN + 1);
  var hari = new Date().toDateString();
  return lembar.getRange(awal, 1, akhir - awal + 1).getValues().filter(function (b) {
    return b[0] && typeof b[0].getTime === 'function' && b[0].toDateString() === hari;
  }).length;
}

function kirimEmail(judul, isi) {
  MailApp.sendEmail(Session.getEffectiveUser().getEmail(), 'Serambi TV: ' + judul, isi);
}
