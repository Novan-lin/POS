# UAT Ombra POS v2.0

Status: belum disetujui klien. Gunakan **Ombra POS QA** pada perangkat/instance terpisah dan data dummy. Jangan mengubah data produksi atau mengirim pembayaran QRIS nyata untuk uji. Isi hasil aktual, status (Lulus/Gagal/Tertunda), bukti dan catatan bersama pengguna. Periksa skenario sesuai APK QA terbaru; fitur dalam pengembangan tidak dianggap lulus.

| ID | Fitur | Langkah uji | Hasil yang diharapkan | Aktual | Status | Catatan klien |
|---|---|---|---|---|---|---|
| UAT-01 | Setup | Instal QA kosong; pilih profil, nama usaha dan Owner/PIN; masuk ulang | Nama/logo O benar; tidak ada data dummy produksi; login sesuai peran | | | |
| UAT-02 | Kasir | Tambah 2 Kopi Rp20.000 dan Fries Rp18.000, bayar tunai Rp100.000 | Satu invoice Rp58.000, kembalian Rp42.000, stok sesuai | | | |
| UAT-03 | QRIS | Pilih QRIS, batal sebelum konfirmasi lalu ulangi dengan konfirmasi simulasi | Batal tidak tercatat; setelah konfirmasi satu invoice dan penerimaan QRIS Rp58.000 | | | |
| UAT-04 | Kombinasi | Bayar Rp58.000: QRIS Rp18.000, tunai diterima Rp50.000 | Cash Rp40.000, QRIS Rp18.000, kembali Rp10.000, satu invoice | | | |
| UAT-05 | Saldo | Setor saldo Rp40.000; gunakan untuk beli Rp58.000 dan sisa QRIS Rp18.000; refund | Saldo kembali Rp40.000; QRIS net Rp0; setoran tetap kewajiban | | | |
| UAT-06 | Open Bill | Simpan dua order berbeda; buka, edit, bayar satu; coba ketuk bayar dua kali | Order lain tetap terbuka; satu invoice; reservasi stok benar | | | |
| UAT-07 | Meja/dapur | Simpan bill meja 03, pindah ke 04, cetak tiket; selesaikan semua pesanan | Nomor antrean sama; tiket lokasi benar; status bayar tidak berubah | | | |
| UAT-08 | Favorit/terlaris | Tandai produk, lakukan beberapa transaksi, filter katalog | Favorit tepat; terlaris sesuai transaksi; bahan tidak muncul | | | |
| UAT-09 | Modifier | Pilih suhu/gula/ukuran/topping; periksa total, tiket, struk | Harga tambahan tepat, pilihan tercetak; stok/HPP sesuai konfigurasi | | | |
| UAT-10 | Split bill | Pisahkan item/tagihan; selesaikan pembayaran masing-masing | Jumlah seluruh pembayaran sama dengan tagihan; tidak ada duplikasi/kehilangan | | | |
| UAT-11 | Diskon/pajak | Uji member/preset/grosir, pajak dan servis; ulangi diskon penuh dengan PIN salah dan benar | Angka sama di detail/struk/laporan; diskon penuh memerlukan persetujuan | | | |
| UAT-12 | Kasbon | Buat piutang dengan DP, pelunasan parsial Cash lalu QRIS | Piutang turun, omzet hanya sekali; kas sesuai shift | | | |
| UAT-13 | Bahan/stok | Buat resep susu 150 ml, stok 1.000 ml; paket 250 ml; cadangkan bill | Kapasitas 4 paket sebelum reservasi; porsi turun sesuai stok dan reservasi | | | |
| UAT-14 | Opname/waste | Catat masuk/keluar/rusak/hitung fisik, uji stok kurang | Mutasi tercatat, stok tidak negatif/di bawah reservasi | | | |
| UAT-15 | Refund | Refund transaksi, pilih barang yang layak kembali | Pengembalian per metode, stok kembali hanya yang dipilih, HPP historis benar | | | |
| UAT-16 | Shift | Modal Rp100.000, transaksi tunai Rp40.000 dan QRIS Rp18.000, pengeluaran Rp5.000, tutup shift | Kas fisik dan harapan Rp135.000; QRIS tidak masuk laci | | | |
| UAT-17 | Hak akses | Kasir mencoba produk/laporan/pengaturan, ganti pegawai ketika operasi tertunda | Akses sesuai peran; tindakan lama tidak berjalan atas sesi baru | | | |
| UAT-18 | Laporan | Atur rentang kalender, periksa omzet, HPP, laba, piutang, saldo, transaksi, tren; eksport XLSX/PDF | Total konsisten dengan transaksi dan rekonsiliasi, format terbaca | | | |
| UAT-19 | Multi-outlet | Buat outlet kedua; pindah, tambah produk/transaksi, restart dan kembali | Data stok/pelanggan/transaksi terpisah; laporan owner konsolidasi lokal | | | |
| UAT-20 | Barcode | Pindai dalam Kasir dengan scanner keyboard, uji kode nol di depan | Produk tepat; bahan tidak tampil; pencarian dibersihkan setelah tambah | | | |
| UAT-21 | Printer | Pasangkan printer 58 dan 80 mm, cetak struk dan tiket; putus koneksi setelah bayar, cetak ulang | Nominal dan invoice tetap sama, tiket tanpa harga, tidak ada transaksi ganda | | | |
| UAT-22 | Backup | Cadangkan data semua outlet, salin keluar perangkat, pulihkan ke instalasi QA terpisah | Data, Open Bill, stok, wallet, shift dan laporan sama | | | |
| UAT-23 | Recovery | Coba sandi salah/file rusak/storage penuh; hentikan aplikasi saat isi keranjang | Data aktif tetap utuh; draf pulih; pembayaran gagal tidak dicatat lunas | | | |
| UAT-24 | Upgrade | Dengan instance terpisah dan data dummy versi sebelumnya, upgrade APK yang paket dan signing-nya sama | Semua data lama tetap ada, tidak perlu uninstall | | | |
| UAT-25 | UI | Uji 960×600, 1024×600, 1280×800, 1366×768, 1920×1080, portrait, font/density besar dan keyboard | Kontrol penting terlihat, teks/nominal tidak bertumpuk, navigasi mudah | | | |
| UAT-26 | Offline | Aktifkan mode pesawat, buat transaksi cash, open bill, cek riwayat dan laporan | Alur inti tetap bekerja; QRIS hanya konfirmasi setelah pengecekan merchant | | | |

## Persetujuan
Nama klien: ____________________   Perangkat/model: ____________________
Versi APK dan SHA-256: ____________________
Tanggal: ____________________   Tester: ____________________
Status keseluruhan: ____________________   Tanda tangan/persetujuan: ____________________

Belum ada kolom aktual atau persetujuan yang diisi; dokumen ini bukan bukti kelulusan UAT.
