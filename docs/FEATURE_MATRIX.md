# Matriks audit fitur (baseline 1.4.3 QA)
Pemeriksaan source awal 31 Desember 2026 (WIB). "Ada" berarti jalur source ditemukan, **bukan** lulus uji perangkat. Status verifikasi ditingkatkan hanya dengan bukti baru.

| Area | Klasifikasi awal | Bukti source / pekerjaan tersisa |
|---|---|---|
| Kasir | Sebagian | MainActivity/Catalog, Checkout, Model.pay; Cash/QRIS/Saldo/Kasbon/Kombinasi. Kombinasi, favorit/terlaris, split, modifier dan regresi telah lulus; perlu uji runtime tablet. |
| Open Bill | Ada belum terverifikasi ulang | Model.saveBill/cancel, reservasi, cek mutasi stale, UAT. |
| Meja | Sebagian | Tables/TableUi: pilih/pindah/selesai; gabung sumber belum dibayar dan split beberapa tagihan per kunjungan; regresi lulus. |
| Pesanan/dapur | Ada belum terverifikasi ulang | Operations.advanceKitchen/completeKitchen, Clients.Kitchen; 1.4.2 tombol selesai semua, tes status pembayaran. |
| Riwayat | Ada belum terverifikasi ulang | Checkout detail/refund/print; uji tanggal, QRIS, kasbon dan refund campuran. |
| Produk | Sebagian | Manage, Model, ImportCatalog; modifier suhu/gula/ukuran/topping konfigurabel, tambahan harga dan bahan, CSV kompatibel; tes lulus. |
| Bundling | Ada belum terverifikasi ulang | Model.components, snapshots, tes stok bersama. |
| Inventori | Sebagian | Manage.Inventory, Change, reserved; Masuk/Keluar/Rusak/Hitung fisik, peringatan stok/expiry; kapasitas dan HPP per porsi ditambahkan dan tes model lulus. |
| Bahan/resep | Sebagian | Model.components menyimpan cost per komponen; unit g/ml/pcs dan konversi kg/L tepat; HPP bahan pilihan dan snapshot historis diuji. |
| Pengeluaran | Ada belum terverifikasi ulang | Manage.Expenses, Report; pembelian stok dipisah dari biaya. |
| Laporan | Sebagian | Reports dan Export: ringkasan, tren, jam, metode, produk, biaya, shift, outlet, PDF/XLSX; laba kotor/hasil operasional, produk kurang laku, perbandingan dan jam ramai ditambahkan; PDF native dan render menunggu. |
| Pelanggan | Ada belum terverifikasi ulang | Clients, CustomerLedger; normalisasi telepon, daftar/import. |
| Membership | Ada belum terverifikasi ulang | CustomerLedger; diskon dan registrasi; audit izin/penonaktifan. |
| Poin | Ada belum terverifikasi ulang | Operations.points/collect; reservasi poin, refundPointShortage. |
| Diskon | Ada belum terverifikasi ulang | Discounts, DiscountSettings; nominal/persen/preset, PIN Owner diskon penuh. |
| Pajak | Ada belum terverifikasi ulang | Bill.tax; pembulatan, extreme values. |
| Layanan | Ada belum terverifikasi ulang | Bill.serviceFee, Store.service; berdasarkan tipe order. |
| Piutang/kasbon | Ada belum terverifikasi ulang | Model.pay, Operations.collect; DP/pelunasan; stale guard UI ada. |
| Saldo titipan | Ada belum terverifikasi ulang | Wallet, Model, Clients; kas vs kewajiban, refund; audit settlement campuran dan restart. |
| Shift | Ada belum terverifikasi ulang | Operations.expected, Team.Shifts; cek laci, kas, setoran, refund. |
| Pegawai/absensi | Ada belum terverifikasi ulang | Operations.Staff/PIN/attendance, Team; uji otorisasi dan aktivitas. |
| Hak akses | Sebagian | Register.owner/manager; Owner/Supervisor/Kasir dan layar terkunci; epoch sesi dan guard asinkron lulus Robolectric; onboarding Owner baru dan legacy safety lulus unit. |
| Printer | [?] fisik | Settings.receiptText, PrintButton; cek perintah ESC/POS, permission, koneksi gagal, 58/80 mm. |
| Backup/restore | Sebagian | Backup AES-GCM PBKDF2, Settings.BackupControls, DailyBackup; backup terenkripsi/restore salah sandi diuji unit; recovery AtomicFile dan uji Room lama sedang berjalan. |
| Multi-outlet | Sebagian | OutletLedger/Outlets, StoreSections; isolasi lokal satu tablet; uji restart, backup semua outlet. |
| Import/export | Ada belum terverifikasi ulang | Transfer, ImportCatalog, Reports.excel/pdf; katalog lengkap/templat; uji 2k baris, ekspor laporan. |
| Barcode | [?] fisik | Operations.scanProduct, Catalog; mode keyboard, bahan disembunyikan; tanpa kamera. |
| Pengaturan | Ada belum terverifikasi ulang | Settings, Team.Modules; toggle dan setup owner/printer/struk/outlet. |

## Kriteria tambahan
- Form rupiah dan kalender dari 1.4.1 tetap dipertahankan.
- Produk berupa list vertikal tanpa foto; bahan tidak tampil di Kasir (1.4.3).
- Jangan mengklaim semua fitur penuh sampai regressions, migrasi dan UAT dilakukan.
