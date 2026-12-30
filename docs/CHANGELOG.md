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
