# Panduan Ombra POS · Kandidat pengembangan

Ombra POS adalah aplikasi kasir Android offline untuk satu tablet dan beberapa outlet lokal. Data outlet tidak disinkronkan melalui internet. QRIS statis dikonfirmasi kasir; aplikasi tidak menjalankan payment gateway.

## Instalasi dan pembaruan tanpa kehilangan data
- Android minimal 8.0 (API 26). Gunakan tablet atau LDPlayer terpisah untuk QA.
- Ombra POS QA memakai package id.ombra.pos.qa, produksi id.ombra.pos. Jangan gunakan QA untuk transaksi nyata.
- Simpan cadangan terenkripsi dari aplikasi lama, salin ke PC, dan uji pemulihan pada perangkat uji.
- Letakkan APK QA yang sesuai di folder releases bersama Install-QA.cmd. Jalankan dengan LDPlayer aktif dan ADB tersedia, atau seret APK ke emulator. Jika signature mismatch, **jangan uninstall**. Gunakan instance uji lain dan pulihkan backup QA bila perlu.
- Rilis produksi harus memakai sertifikat signing produksi asli, package yang sama dan versionCode lebih tinggi. Jangan ganti signing key untuk memperbaiki penolakan Android.

## Setup pemilik
Pada instalasi kosong, isi nama usaha, nama pemilik dan PIN 6–12 digit. Data lama tanpa akun tetap dapat diakses; buat Owner lewat Pegawai agar tablet terkunci.
- Owner: pengaturan, akun pegawai, diskon master, outlet, laporan dan tindakan sensitif.
- Supervisor (manager): produk, stok, laporan, data pelanggan dan refund sesuai akses.
- Kasir: penjualan, Open Bill, pelanggan, status pesanan, shift dan absensi.
- Gunakan Kunci saat berganti pegawai. Simpan PIN Owner dengan aman.
- Pengaturan: lengkapi nama usaha, alamat, penutup struk, logo, fitur, pajak/layanan, label pembayaran, member, meja dan printer. Selesaikan pesanan terbuka sebelum perubahan aturan.

## Kasir
1. Cari produk/barcode, kategori, Favorit atau Terlaris 30 hari. Bahan baku tidak muncul di Kasir.
2. Pilih Dine In/Takeaway, meja dan pelanggan/member jika ada. Ketuk produk, pilih suhu/gula/ukuran/topping apabila dikonfigurasi, serta catatan. Harga tambahan berlaku per item. Ketuk baris untuk mengedit pilihan seluruh jumlah pada baris itu.
3. Periksa jumlah, diskon dan total. Urungkan penghapusan terakhir bila pesanan belum berubah. Diskon penuh manual membutuhkan PIN Owner dan alasan.
4. Simpan pesanan mencadangkan stok dan membuat Open Bill. Isi nama atau meja, lalu buka kembali melalui Open Bill.
5. Pisah tagihan: pilih jumlah tiap baris untuk bagian pertama; bagian lain disimpan di Open Bill. Harga grosir, diskon, poin, pajak dan layanan dialokasikan dengan total tetap. Tagihan split terkunci dari perubahan item, harga dan pelanggan; bayar atau batalkan. Jika poin tidak bisa dibagi utuh, pilih pembagian lain atau lepas poin sebelum split.
6. Pindah meja memindahkan kunjungan dan pesanan aktif. Gabung meja mempertahankan tagihan terpisah dan hanya untuk sumber yang belum pernah dibayar. Selesaikan meja setelah tagihan/tiket selesai.
7. Di Pesanan ubah status dapur atau tekan Selesaikan semua. Status dapur tidak mengubah status pembayaran.

### Pembayaran
- Tunai: Uang pas, saran nominal atau keypad; periksa kembalian.
- QRIS: cek dana di merchant, centang konfirmasi, kemudian selesaikan.
- Tunai + QRIS: isi bagian QRIS, verifikasi dana, bayar bagian tunai. Satu invoice dengan pembagian metode dan kembalian yang benar.
- Kasbon: pilih pelanggan, DP tunai opsional; pelunasan Cash/QRIS dari Pelanggan, bukan penjualan baru.
- Saldo titipan: setor atau gunakan sebagian/penuh, titipkan kembalian; penarikan memerlukan hak yang sesuai. Saldo adalah kewajiban, bukan omzet.
- Cetak ulang melalui Riwayat jika printer gagal. Jangan bayar ulang. Refund: periksa alasan, metode dan jumlah pengembalian, pilih hanya komponen yang layak kembali ke stok. QRIS dikembalikan manual melalui penyedia, saldo kembali ke akun saldo.

## Produk, resep dan inventori
- Tambah produk satuan, harga, modal, kategori, stok minimum, barcode, pajak, grosir, tanggal kedaluwarsa. Tandai Favorit.
- Bahan baku memakai g, ml, pcs. Isi modal per satuan dasar: susu Rp20.000/liter berarti Rp20/ml; resep 150 ml memerlukan HPP Rp3.000.
- Isi resep jumlah bahan per sajian. Paket berisi produk satuan; tidak ada paket bertingkat. HPP memakai snapshot biaya dan komposisi saat dipesan.
- Tambah kelompok pilihan Suhu, Gula, Ukuran, Topping atau khusus; pilih wajib/opsional, satu/banyak, harga tambahan dan bahan jika ada. Bahan pilihan ikut mengurangi stok dan menghitung HPP. Jika tidak memakai bahan, isi modal tambahan. Opsi gratis tanpa modal menggunakan HPP dasar, opsi berbayar tanpa modal ditandai belum lengkap.
- Di Inventori pilih Masuk, Keluar, Rusak/waste, Hitung fisik/opname. Isi alasan. kg untuk g, L untuk ml; 1,25 L = 1.250 ml. Konversi tepat tanpa pecahan unit dasar. Sistem menolak stok di bawah reservasi.
- Estimasi porsi resep/paket menggunakan stok dikurangi Open Bill dan keranjang; tidak memasukkan pilihan tambahan yang belum dipilih. Periksa stok minimum, kedaluwarsa dan riwayat mutasi.
- CSV terbaru menambah kolom Favorit (0/1) dan Opsi JSON, referensi ID resep/paket. Templat 6/16/17 kolom lama tetap dapat diimpor. Impor menambah, bukan mengganti. Atur opsi lewat UI; ekspor mempertahankan JSON. Simpan ID/barcode/telepon sebagai teks.

## Laporan dan shift
Buka shift, isi modal awal, catat kas masuk/keluar, pengeluaran sekali saja. Pembelian persediaan bukan biaya operasional bila tercermin dalam HPP. Tutup shift dengan kas fisik.
Laporan periode kalender membedakan omzet, refund, penjualan bersih, HPP, laba kotor, hasil operasional estimasi, pajak/layanan, terlaris/kurang laku, tren, perbandingan, pembayaran, piutang, titipan dan shift. Penerimaan laci bukan omzet, biaya/modal kosong membuat laba belum lengkap. Produk bruto neto belum dipotong diskon, pajak dan layanan, unit neto memperhitungkan refund.
Ekspor XLSX/PDF sesuai periode. Multi-outlet lokal: Tutup shift sebelum beralih. Jika keranjang masih berisi produk, simpan atau kosongkan dahulu. Pilihan meja, nama pelanggan, dan catatan tanpa produk tetap tersimpan di outlet asal dan tidak menghalangi perpindahan.

## Printer dan barcode
1. Pasangkan printer ESC/POS Bluetooth Classic melalui Android. Pilih di Pengaturan, beri izin Perangkat sekitar di Android 12+.
2. Pilih 58 mm (32 kolom) atau 80 mm (48 kolom), Cetak uji. Periksa logo, identitas, total, metode, kembalian. Tiket dapur tanpa harga.
3. Jika terputus, cek daya/pairing/izin. Cetak ulang dari Riwayat, bukan transaksi ulang.
4. Hubungkan scanner mode keyboard. Fokus pencarian, pindai kode lengkap termasuk nol depan. Kamera belum didukung.

## Backup dan pemulihan
Frasa sandi minimal 8 karakter. Simpan cadangan manual .ombra dan salin keluar tablet; folder cadangan harian memakai jadwal Android. Cek tanggal sukses terakhir dan kegagalan. Cadangan mencakup semua outlet lokal.
### Memeriksa cadangan tanpa mengubah data

1. Di aplikasi yang masih berisi data, simpan file baru dengan nama berbeda di Unduhan. Jangan menimpa satu-satunya cadangan. Gunakan file .ombra, bukan laporan XLSX atau PDF.
2. Di aplikasi tujuan buka **Pengaturan → Cadangan data → Pulihkan dari file .ombra**. Pada pemasangan baru, tombol ini juga tersedia di layar awal.
3. Pilih file, masukkan frasa sandi yang digunakan saat membuatnya, lalu tekan **Periksa isi cadangan**. Sampai di sini aplikasi belum mengganti data. Periksa nama usaha, waktu, serta jumlah produk dan bahan, pelanggan, transaksi dan Open Bill setiap outlet.
4. Jika outlet aktif kosong, lihat outlet lain. Pilih **Buka … setelah pulih** jika tidak ada shift aktif di outlet asal. Jika jumlah data tidak cocok, tekan **Batal** dan cek file lain atau periksa aplikasi asal.
5. Hanya jika isi dan outlet cocok, tekan **Konfirmasi pemulihan**. Tindakan ini mengganti seluruh data lokal, termasuk akun, bukan menggabungkan dua instalasi. Masuk dengan PIN dari cadangan. Periksa Produk dan Riwayat tanpa filter tanggal, kemudian stok, saldo, piutang dan shift. Cadangan satu outlet tidak dapat menggantikan instalasi multi-outlet.

### Jika sebelumnya sudah muncul “Data dipulihkan” tetapi data kosong

- Pastikan aplikasi dan outlet aktif benar. QA 2.0.0 dan Ombra QA Lokal memakai penyimpanan terpisah. Cek **Pengaturan → Outlet dan meja**. Jangan hapus data aplikasi.
- Jika data sebelumnya ada di aplikasi tujuan, gunakan **Periksa data sebelum pemulihan terakhir** di Cadangan data bila tersedia. Masukkan sandi yang dipakai saat pemulihan tersebut. Salinan lokal ini berisi kondisi perangkat tujuan sebelum diganti, bukan salinan otomatis aplikasi asal. Hanya ada satu salinan lokal dan pemulihan berikutnya dapat menggantinya.
- Jika semua outlet di file menunjukkan nol, cari cadangan lain. Periksa versi asal sebelum menyimpan salinan baru. Tidak ada pengambilan data dari server.

## Troubleshooting
| Masalah | Tindakan aman |
|---|---|
| Signature APK berbeda | Hentikan, jangan uninstall; gunakan sertifikat asli atau instance QA lain. |
| Stok kurang | Periksa reservasi, komponen resep/topping/paket, kedaluwarsa. |
| Pembayaran tertahan | Cek shift, nominal, QRIS, pelanggan, poin, diskon, penyimpanan. Jangan bayar dua kali. |
| Printer gagal | Cek izin/koneksi; cetak ulang invoice asli. |
| Data gagal dibuka | Jangan hapus data. Cek ruang, coba lagi, lalu gunakan backup terverifikasi pada perangkat terpisah. |
| Sandi/file backup salah | Gunakan file dan sandi benar; jangan lanjut dengan file rusak. |
| Menu tidak terlihat | Cek role dan fitur aktif, orientasi dan font. |

Penerimaan klien: [UAT.md](UAT.md). Kandidat pengembangan bukan rilis produksi yang disetujui.

## Mengatur poin member (2.0.1)

1. Masuk sebagai Owner. Di Pengaturan → Fitur dan diskon → Fitur, layanan dan pembayaran, aktifkan Pelanggan dan Membership. Diskon member (%) di sini adalah potongan otomatis yang terpisah dari poin.
2. Kosongkan keranjang dan selesaikan Open Bill. Buka Pengaturan → Membership & Loyalitas. Atur belanja per poin, nilai tukar rupiah, minimal poin sekali tukar, batas persentase dan izin menggabungkan dengan diskon member. Tekan **Simpan aturan poin**.
3. Di Kasir, pilih member terdaftar. Periksa jumlah poin dan nominal yang ditawarkan sebelum menyalakan sakelar. Kasir menggunakan sebanyak mungkin poin utuh sesuai batas dan saldo yang tersedia. Penukaran tidak tersedia untuk kasbon.

Tarif awal per outlet mengikuti versi lama. Setiap Rp10.000 setelah potongan sebelum pajak dan layanan menghasilkan 1 poin saat lunas. Setiap poin bernilai Rp1.000 saat ditukar, minimal 1 poin, maksimal 100% sisa belanja dan boleh digabung dengan diskon member.

Contoh: nilai tukar Rp500, batas 10%, sisa belanja Rp18.000 dan saldo 5 poin. Batasnya Rp1.800 sehingga pelanggan dapat memakai 3 poin senilai Rp1.500. Jika minimal tukar 4 poin, transaksi ini belum memenuhi syarat. Batas 0% menghentikan penukaran. Jika penggabungan dimatikan, diskon member diutamakan dan poin disimpan.

Perubahan berlaku untuk saldo poin yang belum dipakai. Transaksi yang sudah selesai tetap memakai nilai penukaran saat itu. Penukaran sebelum split mengikuti batas pesanan asal.
