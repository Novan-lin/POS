# Changelog

## Pengembangan menuju v2.0 (belum rilis)
- Mulai audit Fase 10–11 dari 1.4.3 QA.
- Inventori: estimasi porsi produk resep/paket setelah memperhitungkan stok, Open Bill dan keranjang; HPP komponen saat ini. Riwayat transaksi tetap memakai snapshot biaya ketika dipesan.
- Tambah tes kapasitas produksi.
- Dokumen roadmap, matriks fitur, progres, checkpoint, bug tracker dan test report.
- Versi APK tetap 1.4.3 QA / versionCode 10; belum ada APK baru pada milestone ini.

- Pembayaran kombinasi Tunai + QRIS statis dengan konfirmasi merchant, kembalian, saldo titipan, struk, history dan refund per metode.
- Akumulasi pemakaian bahan tidak lagi overflow Int pada periode laporan panjang.
- Guard sesi pegawai untuk perubahan yang antre/menunggu IO dan callback setelah logout.
- Dokumen UAT awal (belum diisi hasil aktual).

## 1.5.0 QA (kandidat internal)
- Favorit dan terlaris 30 hari, modifier terstruktur suhu/gula/ukuran/topping, bahan/harga tambahan dan snapshot.
- Split bill total tetap, beberapa bill pada satu meja, gabung kunjungan sumber belum dibayar.
- Konversi kg/L, opname/waste, audit stok, validasi settlement.
- Dashboard laba kotor/hasil operasional dan kewajiban, ranking/tren, proteksi overflow, laporan shift dan wallet satu pass.
- Onboarding Owner instalasi baru, pemulihan file atomik, error load dan konfigurasi ikon/backup Android.
- Simulasi seharian, suite Room/performance/render dan panduan pengguna/perangkat/UAT.

## 2.0.0 QA · kandidat awal
- Validasi perubahan resep pada tagihan split, undo dengan validasi stok dan penjagaan bahan/paket nonaktif di domain.
- Layout PDF dipisah untuk menguji pagination tanpa canvas Android.
- Dashboard indikator kinerja dan kewajiban ditata ulang.
- Build QA dan release unsigned tersedia untuk verifikasi; bukan distribusi produksi.

## 2.0.0 QA · kandidat verifikasi akhir
- Laporan dihitung di background, loading/eror dapat dicoba ulang, ekspor memakai snapshot periode dan sesi.
- Validasi cadangan tambahan mencakup total settlement, jumlah komponen, cash change, shift, membership split.
- Uji Room batas SQLite dan rollback lulus, dua pengukuran performa 1k/5k/10k, 7 render final.
- APK QA diverifikasi SHA256/sertifikat/zipalign, Install-QA.cmd memeriksa hash dan berhenti aman saat gagal.
- Release unsigned build terverifikasi, bukan APK produksi. Native PDF dan perangkat fisik/signing asli/UAT masih pending.
