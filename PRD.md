# Ombra POS 1.2 · Kafe Ombra

## Keputusan klien

Target dua minggu untuk satu outlet dan satu tablet Android. Operasi harian sepenuhnya lokal. Instalasi baru dimulai kosong tanpa migrasi Qasir. Pembaruan mempertahankan data Ombra. Multi-outlet, sinkronisasi server dan verifikasi QRIS otomatis ditunda. Identitas outlet tetap melekat pada cadangan tablet. Jika cabang dibuka, tentukan identitas transaksi dan aturan sinkronisasi sebelum menggabungkan data.

Ketentuan berikut menggantikan bagian 1.0 yang berbeda. Fitur opsional dikendalikan Owner melalui Pengaturan. Antarmuka tetap berupa daftar tanpa foto. Setiap fase harus diuji sebelum pemakaian di kasir.

| Fase | Cakupan dan syarat penerimaan |
|---|---|
| 1. Kasir | Uji Cash, QRIS statis, tipe pesanan, pajak per produk, layanan, diskon, label pembayaran, antrean, perubahan status. Total harus sama di layar, riwayat, laporan dan struk. |
| 2. Dapur | Cetak tiket tanpa harga dari Open Bill. Selesaikan pembayaran dengan nomor antrean yang sama. Uji catatan, logo dan ringkasan di printer 58/80 mm. |
| 3. Produk | Cek stok barang jadi dan bahan dalam resep, termasuk paket, pengembalian, grosir, tanggal kedaluwarsa, pemindai keyboard dan CSV. |
| 4. Pegawai | Buat PIN Owner, Supervisor dan Kasir. Uji absensi dan batas akses. Cocokkan modal, transaksi, pelunasan, refund, pengeluaran tunai, mutasi dan kas fisik per shift. |
| 5. Pelanggan | Uji daftar dan impor, membership, poin, survei, kasbon dengan atau tanpa DP serta pelunasan sebagian. Piutang berkurang tanpa penjualan ganda. |
| 6. Laporan | Bandingkan periode, waktu sibuk, produk, pegawai, bahan, laba rugi dan piutang. Periksa Excel dan PDF serta pemulihan cadangan di tablet uji. |

## Uji penerimaan dua minggu

Minggu pertama fokus simulasi satu hari kafe, printer dan stok. Minggu kedua fokus audit transaksi, pengujian perangkat, cadangan dan perbaikan. Durasi merupakan target proyek. Hasil build lokal belum membuktikan kompatibilitas perangkat klien.

---

# Arsip spesifikasi 1.0


**Spesifikasi produk Android · Versi 1.0 · Kafe Ombra**

Kasir membuka aplikasi, mengetuk nama produk, lalu memilih **Bayar** atau **Simpan Bill**. Pemilik bisa mencocokkan penjualan tunai, QRIS, pengeluaran, dan stok dari tablet yang sama saat kafe tutup.

## Lingkup rilis

Satu kafe, satu tablet Xiaomi, sekitar sepuluh transaksi per hari. Aplikasi langsung membuka Kasir tanpa login. Data tersimpan di perangkat dan seluruh pencatatan bisa berjalan dalam mode pesawat. Pembayaran QRIS tetap membutuhkan konfirmasi dari layanan merchant. Target pengerjaan tujuh hari, dengan APK bertanda tangan untuk dipasang langsung oleh pemilik.

**Navigasi** mengikuti mockup Ombra Signature yang disetujui. Urutannya Kasir, Open Bill, Riwayat, Produk, Inventori, Pengeluaran, Laporan, lalu Pengaturan di bawah. Ringkasan bisnis ada di Laporan.

**Batas rilis** mencakup transaksi satu kali bayar, satu mata uang (rupiah), harga final, dan stok produk satuan. Foto, varian, modifier, diskon, pajak tambahan, biaya layanan, meja, resep, impor Qasir, akun, payment gateway, server, dan sinkronisasi berada di luar lingkup. Kasir bisa mulai berjualan tanpa membuka shift.

## Tampilan kasir

- **Tablet landscape.** Sidebar hijau tua di kiri, katalog di tengah, keranjang di kanan. Pencarian dan kategori tetap terlihat saat daftar bergulir. Keranjang bergulir terpisah dengan total dan tombol tindakan tetap terjangkau.
- **Semua ukuran.** Satu produk per baris, nama di kiri, harga rata kanan, tombol tambah di ujung. Ketuk baris atau tombol sekali untuk menambah satu unit. Produk terpilih diberi latar mint dan penanda jumlah. Label Paket membedakan bundling. Produk Habis tetap terbaca dan terkunci.
- **Layar sempit.** Ringkas navigasi, lalu pindahkan keranjang ke layar tersendiri jika konten bertabrakan. Bilah bawah memuat jumlah unit dan total. Kembali ke katalog mempertahankan filter, posisi gulir, dan pesanan.
- **Bahasa visual.** Wordmark ombra. di atas hijau #103E32. Aksen #087E5B menonjolkan Bayar. Simpan Bill memakai garis tepi. Gunakan Plus Jakarta Sans untuk membedakan nama menu dari nominal. Area sentuh minimal 48 dp. Beri umpan balik langsung, tanpa animasi yang menghambat input berikutnya.

## Saat pertama digunakan

Katalog kosong menampilkan tindakan **Tambah produk**. Pemilik mengisi menu secara manual dan bisa mengatur nama usaha, alamat, serta teks penutup struk. Produk contoh dalam dokumen hanya untuk pengujian.

# Alur pesanan dan pembayaran

## Kasir dan Open Bill

1. Cari sebagian nama produk atau pilih kategori. Tampilkan cara menghapus filter jika hasil kosong. Ketukan berulang pada produk yang sama menaikkan jumlah. Keranjang menampilkan harga satuan, jumlah, subtotal per baris dan total.
2. Pilih Dine In atau Takeaway, tambahkan catatan jika perlu. Tombol Bayar dan Simpan Bill aktif setelah ada produk. Simpan draf setiap kali isi berubah agar rotasi layar atau aplikasi tertutup tidak menghilangkan pekerjaan.
3. **Simpan Bill** meminta nama yang terisi. Untuk pelanggan anonim, kasir dapat mengetik “Pelanggan 01”. Setiap bill mendapat nomor unik dan waktu buka sehingga dua nama yang sama tetap dapat dibedakan. Setelah tersimpan, keranjang siap untuk pelanggan berikutnya.
4. **Open Bill** menampilkan nama, nomor, waktu, jumlah, dan total. Buka untuk menambah atau mengurangi item, menyimpan perubahan, membayar, atau membatalkan dengan alasan. Simpan ulang memperbarui bill yang sama. Lindungi keranjang berisi barang sebelum menggantinya dengan bill lain.
5. **Bayar** membuka pilihan Cash atau QRIS terlebih dahulu. Kembali dari salah satu metode mempertahankan pesanan. Hanya pembayaran berhasil yang menghasilkan invoice dan masuk laporan berdasarkan waktu pelunasan.

## Cash

Tampilkan total, uang diterima, tombol Uang Pas dan dua saran, keypad angka dengan 000 dan hapus, lalu kembalian. Jika uang kurang, tampilkan kekurangan dan kunci **Selesaikan Pembayaran**. Memilih saran mengganti nominal sebelumnya.

**Usulan aturan saran.** Untuk total kurang dari Rp15.000, bulatkan ke kelipatan Rp5.000 berikutnya lalu tawarkan Rp20.000. Untuk Rp15.000 sampai di bawah Rp40.000, pilih kelipatan Rp5.000 berikutnya dan Rp50.000. Untuk Rp40.000 sampai di bawah Rp90.000, pilih kelipatan Rp10.000 berikutnya dan Rp100.000. Mulai Rp90.000, gunakan dua kelipatan Rp50.000 berikutnya. Kedua saran harus berbeda dan di atas tagihan. Uang Pas selalu mengisi total persis.

## QRIS statis

Tampilkan nominal dan petunjuk “Periksa pembayaran di aplikasi merchant.” Setelah memastikan dana masuk, kasir mengetuk **Transaksi Selesai**. Sediakan Ganti Metode Pembayaran. Menutup layar sebelum konfirmasi mempertahankan status belum dibayar. Jangan tampilkan keypad atau kembalian.

## Bukti pembayaran

Setelah data tersimpan, tampilkan nomor invoice, total, metode, serta uang diterima dan kembalian khusus Cash. Sediakan **Cetak Struk** dan **Transaksi Baru**. Satu pesanan hanya bisa dilunasi sekali, termasuk saat tombol diketuk dua kali atau aplikasi terhenti saat menyimpan.

# Produk, stok, dan koreksi

## Menambah produk

**Produk Satuan** memerlukan nama, kategori, dan harga jual rupiah positif. Harga modal opsional. Pemilik dapat mengedit kategori, mengatur status aktif dan mengaktifkan Kelola Stok per produk. Jika aktif, masukkan stok awal dan batas minimum dalam unit utuh. Produk tanpa pelacakan stok bisa ditandai habis secara manual.

**Paket Bundling** memerlukan nama, kategori, produk satuan yang sudah ada, jumlah positif per komponen, dan harga jual paket. Tampilkan jumlah harga normal untuk membantu menetapkan harga. Paket memiliki komposisi tetap. Larang paket di dalam paket. Jika komponen wajib habis atau diarsipkan, penjualan paket baru ikut berhenti.

**Contoh uji.** Kopi Susu Aren Rp20.000 dan French Fries Rp18.000 dijual sebagai Paket Santai Rp32.000. Dua paket menghasilkan omzet Rp64.000 dan memakai dua unit masing-masing komponen. Laporan produk menampilkan dua paket terjual. Pemakaian komponen masuk rincian stok.

## Inventori sederhana

- Catat stok masuk, keluar, rusak dan koreksi hasil hitung fisik. Simpan waktu, alasan, jumlah sebelum dan sesudah, serta sumber transaksi bila ada. Tampilkan stok menipis saat tersedia mencapai batas minimum.
- **Usulan reservasi.** Stok tersedia untuk pesanan baru sama dengan stok fisik dikurangi jumlah yang dicadangkan Open Bill. Simpan bill mencadangkan stok. Edit menghitung selisih terhadap cadangan bill itu sendiri. Pembatalan melepas cadangan. Pelunasan mengurangi stok fisik dan melepas cadangan dalam satu proses.
- Jumlahkan kebutuhan produk satuan dan komponen paket dalam satu keranjang sebelum mengecek ketersediaan. Tolak simpan atau bayar jika stok kurang, sebut nama produk dan jumlah tersisa. Tolak koreksi yang membuat stok fisik di bawah cadangan.
- Simpan nama, harga, modal dan komposisi saat item masuk pesanan. Perubahan katalog berlaku bagi penambahan baru. Pisahkan baris bila harga atau komposisi berbeda. Pengarsipan menjaga riwayat dan isi bill terdahulu.

## Riwayat dan koreksi

Cari berdasarkan nomor invoice atau nama pelanggan. Saring menurut tanggal dan metode. Buka rincian untuk mencetak ulang. Cetak ulang memakai nomor invoice lama.

**Usulan refund penuh.** Pilih transaksi lunas, masukkan alasan, pilih barang layak kembali ke stok, dan konfirmasi nominal. Catat pengembalian sekali pada tanggal refund dengan referensi ke transaksi asal. Pengembalian dana QRIS dilakukan melalui penyedia secara terpisah. Makanan terbuang tetap mengurangi stok. Tanpa akun, semua pemegang tablet dapat menjalankan koreksi dan melihat laporan.

# Keuangan, ekspor, dan pemulihan

## Pengeluaran

Catat nama, tanggal, kategori, nominal positif, sumber pembayaran dan catatan opsional. Kategori dapat dikelola sendiri. Bedakan pembelian persediaan dan biaya operasional. Keduanya masuk laporan pengeluaran. Pembelian persediaan yang tercermin dalam HPP tidak dibebankan lagi pada laba.

## Laporan

Filter hari ini, kemarin, tujuh hari terakhir, minggu ini, bulan ini, bulan lalu atau rentang khusus. Pakai tanggal lokal kafe dan sertakan hari terakhir secara penuh. Tampilkan periode di layar dan file ekspor.

- **Penjualan bersih** sama dengan total pembayaran berhasil dikurangi refund pada periode yang dipilih. Open Bill ditampilkan terpisah. Nilai tunai memakai tagihan, bukan uang yang diserahkan sebelum kembalian.
- **Ringkasan** memuat jumlah transaksi lunas, nilai rata-rata saat penjualan, penjualan per produk, produk terlaris, dan rincian Cash serta QRIS. Tampilkan nol dan daftar kosong jika periode belum memiliki transaksi.
- **Estimasi laba** mengurangi penjualan bersih dengan HPP dan biaya operasional. HPP paket menjumlahkan modal semua komponen sesuai jumlahnya. Balikkan HPP hanya untuk barang refund yang kembali ke stok. Jika ada modal yang belum diisi, tandai estimasi belum lengkap dan tunjukkan produk terkait.
- **Excel (.xlsx)** berisi lembar Ringkasan, Transaksi, Detail Produk, Pembayaran, Pengeluaran, dan Laba Rugi. Simpan nominal sebagai angka. **PDF** menampilkan nama usaha, periode, ringkasan, rincian, tanggal cetak dan nomor halaman. Keduanya dapat disimpan dan dibagikan melalui Android. Filter dan total harus konsisten dengan layar.

## Printer dan cadangan

Pemilik memilih printer thermal Bluetooth di Pengaturan, mengatur lebar kertas sesuai model dan menjalankan Cetak Uji. Struk memuat identitas usaha, nomor, waktu, item, jumlah, harga, total, metode, dan kembalian bila tunai. Jika printer mati, tampilkan “Pembayaran tersimpan. Sambungkan printer untuk mencetak ulang.” Uji perangkat fisik menentukan dukungan model dan lebar kertas.

Gunakan pemilih file Android untuk menyimpan backup terenkripsi di luar tablet. Tawarkan cadangan harian ke tujuan yang mendapat izin akses berkelanjutan. Tampilkan waktu keberhasilan terakhir dan kegagalan yang perlu ditangani. Gunakan frasa sandi cadangan yang dapat dipakai di perangkat pengganti.

Sertakan katalog, paket, stok, pesanan, transaksi, pengeluaran dan pengaturan. Sebelum restore, periksa sandi, integritas dan versi data. Tampilkan tanggal cadangan dan konfirmasi penggantian. Buat salinan pemulihan sebelum mengganti data secara atomik. Pertahankan data aktif bila proses gagal.

# Penerimaan rilis

Skenario berikut menjadi acuan uji bersama pemilik. Angka menggunakan contoh menu, bukan data penjualan Ombra.

## Uji transaksi

1. **Tunai.** Dua Kopi Susu Aren dan satu French Fries menghasilkan Rp58.000. Tampilkan Uang Pas, Rp60.000 dan Rp100.000. Nominal Rp50.000 menunjukkan kurang Rp8.000. Rp100.000 menghasilkan kembalian Rp42.000. Ketuk selesai dua kali dan pastikan hanya ada satu invoice.
2. **QRIS.** Buka tagihan Rp58.000, pilih QRIS, lalu kembali. Omzet belum berubah. Setelah konfirmasi merchant dan Transaksi Selesai, laporan bertambah Rp58.000 pada QRIS saja.
3. **Open Bill.** Simpan dua bill bernama Andi. Buka ulang aplikasi, edit salah satunya, bayar setelah tengah malam. Hanya bill itu yang ditutup. Penjualan masuk tanggal pembayaran.
4. **Paket.** Sediakan tiga French Fries. Simpan dua Paket Santai dalam bill. Tersisa satu untuk dijual. Tolak dua pesanan satuan berikutnya dalam satu keranjang. Batalkan bill dan pastikan tiga unit tersedia lagi. Jual dua paket dan cek omzet Rp64.000 serta sisa satu.
5. **Laporan.** Dalam periode kosong, catat Cash Rp58.000 dan QRIS Rp32.000, HPP total Rp35.000 serta biaya operasional Rp10.000. Layar, XLSX dan PDF harus menunjukkan penjualan Rp90.000 serta estimasi laba Rp45.000.

## Uji perangkat dan kegagalan

6. Uji mode pesawat, rotasi, nama panjang, ukuran font besar, layar sempit dan tablet Xiaomi. Hentikan aplikasi saat ada draf. Buka kembali dan periksa kuantitas serta total.
7. Matikan printer saat pembayaran. Hubungkan kembali dan cetak ulang. Cocokkan invoice dan stok. Uji juga penyimpanan penuh agar transaksi yang gagal tidak ditandai lunas.
8. Pulihkan cadangan ke instalasi bersih. Cocokkan saldo stok, satu Open Bill dan total laporan. Ulangi dengan sandi salah dan file rusak. Data aktif harus tetap utuh.

## Rencana tujuh hari

**Hari 1–2.** Siapkan SDK, build Android Kotlin, Compose dan Room. Cek model tablet, versi Android, printer dan lebar kertas. Uji cetak awal. Bangun katalog, paket dan keranjang adaptif.

**Hari 3–4.** Integrasikan Open Bill, inventori, Cash, QRIS, riwayat dan koreksi. Uji transaksi ganda dan pemulihan draf.

**Hari 5–6.** Selesaikan pengeluaran, laporan, XLSX, PDF, backup, restore dan pencetakan. Cocokkan data lintas modul.

**Hari 7.** Jalankan delapan skenario di atas, perbaiki temuan, uji pemasangan APK bertanda tangan dan serahkan cadangan uji beserta panduan pemulihan. Catat hasil nyata per skenario sebelum menyatakan rilis siap.
