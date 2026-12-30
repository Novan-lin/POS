# Ombra POS 1.4.0 QA · Penyempurnaan antarmuka tablet

Gunakan data contoh. Cadangkan data QA lebih dahulu melalui Pengaturan. Seret `Ombra-POS-1.4.0-qa.apk` ke LDPlayer atau jalankan `Install-QA.cmd` dari folder yang sama untuk emulator-5554. Buka ikon O hijau **Ombra POS QA**. Paket ini memperbarui QA 1.3.1 dan tetap terpisah dari aplikasi produksi. Jika instalasi ditolak, jangan hapus aplikasi lama.

## Uji penerimaan di tablet

| Tahap | Langkah | Hasil yang diharapkan |
|---|---|---|
| A | Buka Kasir dalam posisi mendatar. Tekan menu, lalu pilih Meja, Pesanan dan Kasir. | Ikon O tampil di peluncur. Label menu dapat dibuka pada layar ringkas. Nomor meja dan status pesanan tetap terbaca. |
| B | Buka shift dari kasir. Pilih meja 03 dan tambah Latte Rp18.000. Tekan Varian / catatan, pilih Es dan simpan. Tambah Latte lagi dan pilih Panas. | Shift terbuka tanpa meninggalkan Kasir. Dua baris Latte berbeda, total Rp36.000. Varian berlaku untuk seluruh jumlah pada satu baris dan tidak mengubah harga. |
| B | Tekan ikon hapus pada jumlah satu lalu Urungkan. Tambahkan item hingga daftar dapat digulir. | Item kembali dengan pilihan semula. Total dan Bayar tetap terlihat. |
| C | Tambah produk Rp22.000. Bayar menggunakan Tunai dan pilih Rp100.000. | Tagihan Rp58.000. Kembalian Rp42.000. Setelah pembayaran muncul ringkasan dan tombol Transaksi baru. Buka rincian, cetak dan periksa varian. |
| C | Pilih QRIS. Ketuk teks konfirmasi, lalu ganti metode dan kembali ke QRIS. | Konfirmasi harus dipilih lagi. Gunakan data contoh tanpa transfer uang. |
| D | Tambahkan nama tanpa mendaftar. Simpan pesanan lalu buka Open Bill. Coba Detail, Lanjutkan, dan Bayar. | Ketiga pilihan tersedia per pesanan. Pesanan lain di keranjang harus diselesaikan atau disimpan dulu. |
| D | Pilih Bayar dan pilih pelanggan untuk kasbon. Pilih member, periksa kembali harga dan diskon. | Daftar pelanggan terbuka langsung dari dialog metode. Kembali ke metode pembayaran setelah memilih pelanggan. |
| E | Buka Laporan, pilih Operasional, lalu Piutang atau Saldo titipan. Buka Pengaturan dan pilih Fitur dan diskon. | Pilihan laporan dan bagian pengaturan dapat dicari tanpa menggeser deretan tab ke samping. |
| F | Uji mendatar, tegak dan font besar. Buka keyboard pada pencarian serta catatan. Uji pesanan panjang, pelanggan dengan saldo, dan pembayaran dengan kembalian. | Periksa ruang untuk nama panjang, angka, tombol tutup, footer dan keyboard. Catat ukuran layar serta tangkapan layar jika ada masalah. |

## Pengujian pengembang

- `./gradlew testQaUnitTest assembleQa lintQa` menjalankan pengujian unit, membangun APK, dan memeriksa Android Lint.
- `./gradlew -PtabletPreview testQaUnitTest --tests '*TabletPreviewTest'` merender tampilan Android dengan Robolectric. Hasil di `build/tablet-preview/`. Unduhan dependensi Android dibutuhkan pada penggunaan pertama.
- Uji render memeriksa bahwa layar terbentuk dan menghasilkan konten. Periksa gambar secara visual untuk memahami tata letak. Uji sentuhan, keyboard, pemasangan, dan pencetakan tetap perlu dilakukan di perangkat target.
