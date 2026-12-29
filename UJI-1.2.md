# Uji penerimaan Ombra POS 1.2

Gunakan emulator kosong untuk simulasi. Jangan masukkan data contoh ke tablet produksi. Cadangkan tablet sebelum memasang pembaruan.

## Simulasi satu shift

1. Buat Owner dan Kasir di Pegawai. Pastikan Kasir tidak bisa membuka Laporan, mengubah produk atau memproses refund. Catat absensi masuk.
2. Aktifkan Shift, Pelanggan, Membership, Kasbon, Antrean, Dapur, Pajak, Diskon, Grosir dan Layanan. Atur layanan Dine In 5% dan diskon member 10%. Angka ini hanya untuk pengujian.
3. Buat produk Kopi seharga Rp20.000, pajak 10%, modal Rp5.000 dan stok 10. Masukkan harga grosir Rp18.000 mulai dua unit. Buat satu pelanggan member. Buka shift dengan Rp100.000.
4. Pilih member, pesan dua Kopi dan simpan sebagai Open Bill. Inventori harus menunjukkan fisik 10 dan tersedia 8. Cetak tiket dapur. Pastikan ada jumlah, antrean dan catatan tanpa harga. Ubah status hingga Siap.
5. Lanjutkan bill. Periksa subtotal Rp36.000, potongan Rp3.600, pajak Rp3.240, layanan Rp1.620 dan tagihan Rp37.260. Terima tunai Rp40.000. Kembalian Rp2.740. Pastikan nomor antrean sama, stok 8, member mendapat 3 poin, laba sebelum biaya lain Rp24.020. Tandai pesanan selesai.
6. Buat produk Air seharga Rp10.000 tanpa pajak. Gunakan Takeaway dengan layanan 0%. Jual satu Air kepada pelanggan nonmember via kasbon dengan DP tunai Rp2.000. Pastikan piutang Rp8.000. Lunasi Rp3.000 tunai dan Rp5.000 melalui QRIS simulasi.
7. Catat pengeluaran Rp5.000 dari Kas tunai. Di Laporan periksa penjualan Rp47.260, penerimaan Cash Rp42.260, QRIS Rp5.000 dan piutang Rp0. Tutup shift dengan Rp137.260. Selisih harus nol. Catat absensi pulang.
8. Buka shift baru dan uji refund penuh sebagai Supervisor atau Owner. Pilih barang yang benar-benar kembali. Pastikan metode pengembalian, saldo kas, poin dan stok sesuai. Jangan melakukan refund riil di aplikasi merchant sewaktu simulasi.

## Uji perangkat

- Ulangi dengan mode pesawat dan Bluetooth aktif. Uji kedua lebar printer yang tersedia. Putuskan koneksi saat cetak dan pastikan cetak ulang tidak membuat penjualan baru.
- Gunakan barcode produk dan pemindai mode keyboard. Uji impor CSV yang valid, nomor duplikat dan baris rusak. Impor gagal tidak boleh mengubah sebagian data.
- Buat Susu 300 ml seharga Rp15 per ml dan Latte memakai 150 ml. Pesan paket dua Latte. Stok harus habis setelah dibayar. HPP paket Rp4.500.
- Ekspor Excel dan PDF. Buka ulang di PC dan cocokkan angka dengan tablet.
- Simpan cadangan terenkripsi di luar tablet, lalu pulihkan ke perangkat uji terpisah. Cocokkan produk, pelanggan, PIN, tagihan terbuka, shift dan riwayat.
- Periksa pembaruan di atas APK 1.1 berisi data uji. Simpan bukti hasil dan catat model perangkat, Android, resolusi layar dan printer.
