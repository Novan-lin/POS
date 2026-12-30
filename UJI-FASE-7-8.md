# Checklist QA Ombra POS Fase 7–8

## Instalasi aman

Gunakan APK **Ombra POS QA** (`id.ombra.pos.qa`) pada emulator/perangkat uji. Ini aplikasi terpisah dari Ombra POS produksi (`id.ombra.pos`), jadi tidak perlu menghapus atau mengganti aplikasi lama. Jangan masukkan data pelanggan asli atau melakukan pembayaran sungguhan. Jika menyimpan data uji, backup sebelum mengganti APK QA. APK produksi tetap harus ditandatangani dengan kunci lama dan versionCode lebih tinggi.

## Skenario pengujian (data contoh)

| Skenario | Langkah dan hasil yang diharapkan |
|---|---|
| PIN/akses/absensi | Buat Owner dan Kasir; masuk dengan PIN salah (ditolak), lalu benar. Kasir tidak dapat membuka Produk, Inventori, Laporan atau Pengaturan. Absen masuk/pulang tersimpan sekali per tindakan. Owner bisa atur pengguna, fitur dan shift. |
| Outlet | Buat Cabang Barat, tutup shift dan kosongkan/simpan keranjang sebelum pindah. Masuk ulang sebagai Owner. Stok/riwayat/pelanggan/saldo awal cabang kosong. Buat transaksi Q, kembali ke outlet utama dan pastikan data Q tidak muncul di sana. Di Laporan > Semua Outlet, periksa angka kedua outlet dan total; Supervisor hanya melihat outlet aktif. Tutup aplikasi, buka kembali; outlet aktif tetap sama. |
| Produk/CSV | Buat susu 300 ml, modal Rp15/ml, Latte beresep 150 ml, paket dua Latte, barcode 001, harga grosir dan pajak serta tanggal kedaluwarsa. Ekspor katalog lengkap; coba impor ke outlet uji kosong. Resep/paket, stok dan atribut harus sama. Coba impor ulang (ditolak tanpa perubahan parsial), templat enam kolom lama dan templat pelanggan dengan nomor HP awalan 0. |
| Inventori/scan | Scan barcode mode keyboard dan pilih Tambah; cek stok kurang dan cadangan Open Bill. Jual dua Latte (stok susu berkurang 300 ml, HPP Rp4.500). Uji masuk/keluar/rusak/hitung fisik dan refund stok. Produk kedaluwarsa atau dalam tujuh hari muncul di banner dan Inventori; nonaktif tidak ikut. |
| Diskon dan harga | Coffee Rp20.000, grosir 2 unit Rp18.000, member 10%, pajak 10%, Dine In 5%: subtotal Rp36.000, diskon Rp3.600, pajak Rp3.240, layanan Rp1.620, total **Rp37.260**. Buat preset diskon nominal/persen di Pengaturan, coba di kasir. Hapus preset dan cek transaksi lama tidak berubah. |
| Open Bill/dapur/struk | Simpan bill dua pelanggan dengan nama sama, buka kembali dan edit hanya salah satu, pastikan nomor antrean berbeda dan tetap saat bayar. Coba status Baru → Diproses → Siap → Selesai; setelah mengubah order yang siap, status kembali Baru. Cetak tiket dapur tanpa harga, catatan, label pembayaran, logo, struk ringkas dan normal (58/80 mm). Matikan printer lalu cetak ulang invoice yang sama. |
| Pembayaran/QRIS | Cash kurang ditolak; uang pas dan kembalian tepat. QRIS statis: tombol selesai hanya setelah simulasi konfirmasi merchant, jangan kirim dana. Nonaktifkan QRIS setelah pesanan kosong dan pastikan metode hilang. Ketuk Bayar dua kali, satu transaksi saja. |
| Member/kasbon/survei | Daftarkan member; nomor 08/+628 tidak membuat akun ganda. Poin bertambah saat lunas dan tidak bisa dipakai dua Open Bill bersamaan. Kasbon Rp20.000, DP Rp5.000, pelunasan Cash Rp5.000 dan QRIS simulasi Rp10.000: piutang nol; omzet tetap Rp20.000. Uji refund, survei 1–5 hanya sekali dan lihat laporan. |
| Saldo titipan/shift | Modal laci Rp100.000. Pelanggan terdaftar membeli Rp58.000, bayar Cash Rp100.000, titip Rp40.000, kembali tunai Rp2.000. Saldo pelanggan Rp40.000, laci Rp198.000, omzet Rp58.000. Pesanan kedua Rp58.000: gunakan saldo Rp40.000 + QRIS simulasi Rp18.000; saldo nol, omzet Rp116.000. Refund pesanan kedua mengembalikan Rp40.000 ke saldo dan Rp18.000 QRIS terpisah, laci tetap Rp198.000. Uji setor/tarik (tarik hanya manager), saldo kurang ditolak, laporan saldo dan pembayaran sesuai. |
| Laporan | Periksa filter hari/bulan/kustom, tren harian/bulanan/jam, produk, transaksi, HPP/laba-rugi, pengeluaran, arus pembayaran, piutang, saldo titipan, kasir, shift dan survei. Ekspor XLSX/PDF dan bandingkan dengan angka layar dan outlet. Jangan hitung setor saldo sebagai omzet. |
| Backup & upgrade | Backup terenkripsi seluruh outlet, pulihkan ke QA yang kosong, uji sandi salah dan file rusak (data aktif tetap). Uji format lama tanpa wallet/outlet melalui backup dummy. Uji pemulihan file satu outlet pada perangkat QA multi-outlet (ditolak). Update produksi hanya di perangkat uji yang memakai APK dengan tanda tangan asli, jangan hapus data. |
| UI/responsif | Seluruh menu: Kasir, Open Bill, Riwayat, Produk, Inventori, Pengeluaran, Laporan, Pengaturan, Shift, Pegawai, Pelanggan, Pesanan. Cek 320/360/720/840/1090 dp, portrait/landscape, font besar, keyboard tampil, scroll dialog, tombol dapat ditekan serta nilai rupiah tidak terpotong. Cek dialog pilih saldo, menu outlet, preset diskon, dan impor CSV. |

Catat tiap skenario sebagai PASS/FAIL, versi APK, model perangkat, Android, ukuran layar, printer dan bukti hasil. Unit test tidak menggantikan tes fisik. Jangan nyatakan rilis produksi siap sebelum pengujian perangkat dan tanda tangan rilis diverifikasi.

## Uji penerimaan 1.3.0 QA · Meja dan member

Gunakan data contoh di **Ombra POS QA**. Pastikan ada produk Rp20.000 tanpa pajak, layanan, grosir atau promo. Buka shift jika aktif. Simpan hasil aktual dan foto layar bila perilaku berbeda.

1. Di Pengaturan > Fitur, layanan dan pembayaran, aktifkan Membership. Kosongkan kolom Diskon member lalu ketik angka 1. Simpan dan buka ulang. Ulangi untuk angka 2 hingga 9. Kolom kosong dan 101 harus menonaktifkan tombol simpan. Pastikan 0 dan 10 tetap diterima.
2. Pilih 5%, lalu daftarkan member. Di Kasir pilih member dan satu produk. Buka Dine In > Pilih meja > 01. Total harus Rp19.000. Simpan Bill. Meja 01 berwarna oranye dan menampilkan Open Bill. Tutup dan buka kembali aplikasi. Meja dan potongan harus tetap sama.
3. Buka 01 lewat Meja dan tambahkan produk kedua. Simpan lagi. Harus ada satu bill senilai Rp38.000. Pindahkan ke meja 03. Cek tiket dapur, riwayat dan struk. Meja 01 sekarang bebas. Bayar tanpa transaksi sungguhan. Meja 03 tetap terisi sampai Selesai Meja.
4. Pilih meja 03 lagi dan tekan Tambah pesanan. Pastikan transaksi pertama tidak ditagih ulang. Pindah setelah membayar harus menjaga nomor pada struk lama dan memakai meja baru pada tiket dapur aktif. Pastikan pesanan bisa dilanjutkan hingga Selesai.
5. Coba memindahkan ke meja terisi dan menyelesaikan meja dengan tagihan terbuka. Kedua tindakan harus ditolak. Setelah tagihan diselesaikan, tekan Selesai Meja dan konfirmasi. Pengunjung selanjutnya tidak boleh melihat transaksi sebelumnya di panel meja.
6. Coba Open Bill tanpa nama menggunakan nomor meja. Coba Takeaway dari keranjang baru. Pilihan meja dan nomor meja pada tiket Takeaway harus hilang.
7. Owner dapat menambah, mengganti nama dan menghapus meja kosong. Nama duplikat harus ditolak. Pastikan Kasir tidak memiliki akses ke pengaturan meja. Pastikan setiap outlet menyimpan meja masing-masing.
8. Verifikasi centang dana QRIS masuk wajib dikonfirmasi manual sebelum transaksi atau pelunasan kasbon. Ubah nominal pelunasan dan pastikan konfirmasi direset. Uji titipan sebagian lalu ubah uang diterima menjadi uang pas agar titipan sebelumnya tidak terbawa.
