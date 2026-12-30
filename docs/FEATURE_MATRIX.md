# Matriks audit fitur (baseline 1.4.3 QA)
Pemeriksaan source awal 31 Desember 2026 (WIB). "Ada" berarti jalur source ditemukan, **bukan** lulus uji perangkat. Status verifikasi ditingkatkan hanya dengan bukti baru.

| Area | Klasifikasi awal | Bukti source / pekerjaan tersisa |
|---|---|---|
| Kasir | Sebagian | MainActivity/Catalog, Checkout, Model.pay; Cash/QRIS/Saldo/Kasbon/Kombinasi. Cash+QRIS tiga tes lulus; favorit, terlaris cepat dan split bill belum ada. |
| Open Bill | Ada belum terverifikasi ulang | Model.saveBill/cancel, reservasi, cek mutasi stale, UAT. |
| Meja | Sebagian | Tables/TableUi: pilih/pindah/selesai; gabung meja belum tersedia, evaluasi kebutuhan dan aturan visit. |
| Pesanan/dapur | Ada belum terverifikasi ulang | Operations.advanceKitchen/completeKitchen, Clients.Kitchen; 1.4.2 tombol selesai semua, tes status pembayaran. |
| Riwayat | Ada belum terverifikasi ulang | Checkout detail/refund/print; uji tanggal, QRIS, kasbon dan refund campuran. |
| Produk | Sebagian | Manage, Model, ImportCatalog; opsi teks panas/es/catatan harga tetap; ukuran/gula/topping berharga belum ada. |
| Bundling | Ada belum terverifikasi ulang | Model.components, snapshots, tes stok bersama. |
| Inventori | Sebagian | Manage.Inventory, Change, reserved; Masuk/Keluar/Rusak/Hitung fisik, peringatan stok/expiry; kapasitas dan HPP per porsi ditambahkan dan tes model lulus. |
| Bahan/resep | Sebagian | Model.components menyimpan cost per komponen; unit g/ml/pcs, konversi kg/l ke unit dasar belum ada. |
| Pengeluaran | Ada belum terverifikasi ulang | Manage.Expenses, Report; pembelian stok dipisah dari biaya. |
| Laporan | Sebagian | Reports dan Export: ringkasan, tren, jam, metode, produk, biaya, shift, outlet, PDF/XLSX; perlu cek laba kotor tersendiri, produk kurang laku, konsistensi perbandingan/ekspor. |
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
| Hak akses | Sebagian | Register.owner/manager; Owner/Supervisor/Kasir dan layar terkunci; epoch sesi dan guard asinkron ditambahkan; Robolectric dan onboarding Owner produksi masih perlu. |
| Printer | [?] fisik | Settings.receiptText, PrintButton; cek perintah ESC/POS, permission, koneksi gagal, 58/80 mm. |
| Backup/restore | Sebagian | Backup AES-GCM PBKDF2, Settings.BackupControls, DailyBackup; perlu pemulihan/DB lama dan kegagalan storage. |
| Multi-outlet | Sebagian | OutletLedger/Outlets, StoreSections; isolasi lokal satu tablet; uji restart, backup semua outlet. |
| Import/export | Ada belum terverifikasi ulang | Transfer, ImportCatalog, Reports.excel/pdf; katalog lengkap/templat; uji 2k baris, ekspor laporan. |
| Barcode | [?] fisik | Operations.scanProduct, Catalog; mode keyboard, bahan disembunyikan; tanpa kamera. |
| Pengaturan | Ada belum terverifikasi ulang | Settings, Team.Modules; toggle dan setup owner/printer/struk/outlet. |

## Kriteria tambahan
- Form rupiah dan kalender dari 1.4.1 tetap dipertahankan.
- Produk berupa list vertikal tanpa foto; bahan tidak tampil di Kasir (1.4.3).
- Jangan mengklaim semua fitur penuh sampai regressions, migrasi dan UAT dilakukan.
