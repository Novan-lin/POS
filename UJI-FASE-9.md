# Ombra POS 1.3.1-qa · Fase 9

APK ini memperbarui **Ombra POS QA** (id.ombra.pos.qa). Aplikasi produksi dan data produksinya tetap terpisah. Cadangkan data QA jika masih dibutuhkan. Gunakan data contoh.

Seret `releases/Ombra-POS-1.3.1-qa.apk` ke LDPlayer atau jalankan `releases\Install-QA.cmd` untuk emulator-5554. Jika tanda tangan ditolak, jangan hapus aplikasi. Catat pesan ADB dan versi APK sebelumnya.

## Uji di LDPlayer atau tablet

| Alur | Langkah dan hasil yang diharapkan |
|---|---|
| Diskon lama | Masukkan latte Rp20.000 dan air Rp5.000. Beri diskon Rp20.000 lalu hapus latte. Kasir menerima pemberitahuan dan tagihan kembali Rp5.000. Cash Rp0 tidak bisa diselesaikan. |
| Diskon penuh | Buat akun Owner di Pegawai. Beri diskon manual 100%. Uji alasan kosong dan PIN salah. Keduanya harus gagal. Masukkan alasan dan PIN Owner yang benar. Periksa nama kasir, pemberi persetujuan, nominal dan alasan di log. |
| Member | Uji angka 1 sampai 9 satu per satu di pengaturan. Simpan, buka ulang, lalu pilih member dan latte Rp20.000. Diskon harus Rp200 hingga Rp1.800 sesuai tarif. Bila 5%, batas diskon tambahan Rp19.000. Tarif membership 100% yang diatur pemilik dan penukaran penuh dengan poin tetap diperbolehkan. |
| Produk | Simpan dua produk di Open Bill, nonaktifkan salah satunya lalu buka kembali. Coba tambah jumlah, simpan dan bayar. Ketiganya harus gagal sampai produk bermasalah dihapus atau diaktifkan lagi. |
| Bahan dan bundel | Buat paket latte dengan resep susu. Uji tanggal kedaluwarsa susu kemarin dan hari ini. Tanggal kemarin memblokir penjualan. Hari ini masih boleh dijual. Tanggal yang sudah diisi tetap diperiksa meski pengingat dimatikan. |
| Poin | Atur diskon member 0%. Jual latte Rp20.000 untuk mendapat 2 poin. Tukarkan pada pesanan air Rp5.000 dan simpan bill. Refund latte harus tertahan karena 2 poin dicadangkan. Lepas poin dan simpan perubahan. Coba juga setelah poin benar-benar dibelanjakan. Refund yang membuat saldo minus tetap ditahan. Jangan kembalikan uang sebelum konfirmasi berhasil. |
| Pindah meja | Dengan Dapur aktif, bayar di 02 lalu pindahkan ke 03. Struk awal tetap 02. Pesanan aktif harus menuju 03. Selesai Meja terkunci sampai seluruh tiket selesai atau dibatalkan. Selesaikan di Pesanan, lalu lepaskan meja secara manual. |
| Takeaway | Buka Open Bill meja 01, ganti ke Takeaway. Pastikan pengingat pelepasan tampil. Bayar lalu lepaskan meja secara manual. |
| Pembaruan | Buka ulang aplikasi, cocokkan transaksi lama, Open Bill, pelanggan dan stok. Periksa keyboard pada tablet serta cetak ulang struk di printer Bluetooth. |

## Verifikasi pengembang

Jalankan `./gradlew testQaUnitTest assembleQa lintQa`. Pengujian lokal memeriksa logika Kotlin. Pengujian antarmuka, printer dan instalasi di perangkat perlu dilakukan terpisah. Perubahan ini tidak menulis ulang transaksi lama atau menghapus saldo poin negatif yang sudah terjadi.
