// node uji.js <Code.gs> : menjalankan skrip dengan tiruan layanan Google.
const vm = require('vm'), fs = require('fs'), assert = require('assert');
const baris = [], surat = [];
const ctx = {
  SpreadsheetApp: { getActiveSpreadsheet: () => ({ getSheets: () => [{
    appendRow: r => baris.push(r), getLastRow: () => baris.length,
    getRange: (r, c, n) => ({ getValues: () => baris.slice(r - 1, r - 1 + n).map(x => [x[0]]) }) }] }) },
  LockService: { getScriptLock: () => ({ waitLock() {}, releaseLock() {} }) },
  ContentService: { createTextOutput: s => s },
  MailApp: { sendEmail: (ke, judul, isi) => surat.push([ke, judul, isi]) },
  Session: { getEffectiveUser: () => ({ getEmail: () => 'pemilik@contoh' }) },
};
vm.createContext(ctx); vm.runInContext(fs.readFileSync(process.argv[2], 'utf8'), ctx);
const sah = { merek: 'Xiaomi', tipe: 'MiTV-AXSO2', android: '11', aplikasi: '1.0', negara: 'Indonesia', status: 'berhasil' };
const kirim = o => ctx.doPost({ postData: { contents: typeof o === 'string' ? o : JSON.stringify(o) } });

assert.strictEqual(kirim(sah), 'ok');
assert.strictEqual(baris.length, 1);
assert.strictEqual(JSON.stringify(baris[0].slice(1)), JSON.stringify(['Xiaomi', 'MiTV-AXSO2', '11', '1.0', 'Indonesia', 'berhasil']));
assert.ok(typeof baris[0][0].getTime === 'function');
for (const rusak of [{ ...sah, email: 'a@b' }, { ...sah, merek: '=HYPERLINK("x")' }, { ...sah, tipe: '+1' },
  { ...sah, negara: 'Jerman' }, { ...sah, status: 'mungkin' }, { ...sah, merek: 'x'.repeat(41) },
  { ...sah, android: 11 }, {}, 'bukan json', 'null', '[1]']) assert.strictEqual(kirim(rusak), 'ditolak', JSON.stringify(rusak));
assert.strictEqual(baris.length, 1);
// Sampai lima per hari dikirim satu per satu, selebihnya menunggu ringkasan.
for (let i = 0; i < 9; i++) kirim(sah);
assert.strictEqual(surat.length, 5);
ctx.ringkasanHarian();
assert.strictEqual(surat.length, 6);
assert.ok(surat[5][2].includes('10'));
// Batas harian melindungi lembar dari banjir kiriman.
for (let i = 0; i < 600; i++) kirim(sah);
assert.strictEqual(baris.length, 500);
console.log('LULUS');
