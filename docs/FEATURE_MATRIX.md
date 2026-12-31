# Matriks audit fitur Ombra POS 2.0 QA

Klasifikasi berdasarkan implementasi, kompilasi Android dan regresi nyata di TEST_REPORT. "Berfungsi penuh (dev)" berarti alur development yang dapat dijalankan telah lulus, **bukan** bukti UAT atau perangkat fisik.

| Area | Klasifikasi akhir dev | Bukti / tindak lanjut |
|---|---|---|
| Kasir | Berfungsi penuh (dev) | Cash/QRIS/kombinasi/saldo/kasbon; favorit, terlaris, varian, split, undo dan pencegahan duplikasi; MixedPayment, FavoriteRanking, Modifier, SplitBill, AuditFinal, CafeDay. |
| Open Bill | Berfungsi penuh (dev) | Reservasi, simpan/edit/batal/bayar, nama ganda dan pemulihan; Store, PhaseSeven, SplitBill, Room. |
| Meja | Berfungsi penuh (dev) | Pilih, pindah, finish, split per visit, merge sumber belum dibayar; Tables, SplitBill. |
| Pesanan/dapur | Berfungsi penuh (dev) | Status dan nomor, selesai semua tanpa mengubah pembayaran; Kitchen, PhaseNine, CafeDay. Tiket printer nyata pending. |
| Riwayat | Berfungsi penuh (dev) | Kalender/metode, detail, refund dan snapshot; Store, MixedPayment, CafeDay, render. |
| Produk | Berfungsi penuh (dev) | Favorit, varian suhu/gula/ukuran/topping, tambahan harga/HPP, barcode, stok, pajak/grosir; Catalog, Modifier, FavoriteRanking. |
| Bundling | Berfungsi penuh (dev) | Gabungan komponen/stock shared, snapshot HPP, wholesale; Store, Operations, ProductionCapacity. |
| Inventori | Berfungsi penuh (dev) | Masuk/keluar/waste/opname, mutasi, stok minimum/expiry, estimasi porsi; InventoryLedger, ProductionCapacity, CafeDay. |
| Bahan/resep | Berfungsi penuh (dev) | Konversi g/kg dan ml/L, bahan pilihan, stock+HPP, penjagaan resep split; Modifier, InventoryLedger, AuditFinal. |
| Pengeluaran | Berfungsi penuh (dev) | Biaya operasional vs pembelian, sumber kas, laporan; Operations, Store, CafeDay. |
| Laporan | Berfungsi sebagian verifikasi | Dashboard, laba kotor/hasil usaha, tren/ranking, jam ramai, perbandingan, kewajiban, XLSX dan layout PDF lulus; native PDF pada perangkat Android masih pending. |
| Pelanggan | Berfungsi penuh (dev) | Duplikasi nomor, perubahan nama, import, daftar/detail; PhaseSeven, Operations, Catalog. |
| Membership | Berfungsi penuh (dev) | Diskon member, registrasi dan izin; Tables, PhaseSeven, CafeDay. |
| Poin | Berfungsi penuh (dev) | Reservasi, penukaran, pelunasan/refund, batas pembagian utuh; PhaseSeven, PhaseNine, SplitBill. |
| Diskon | Berfungsi penuh (dev) | Preset/manual, nominal/persen/member, approval gratis dan snapshot; DiscountPreset, PhaseNine, Tables. |
| Pajak | Berfungsi penuh (dev) | Pajak proporsional dan pembulatan, split exact; Operations, Modifier, SplitBill. |
| Layanan | Berfungsi penuh (dev) | Dine In/Takeaway, alokasi split; Operations, Tables, SplitBill. |
| Piutang/kasbon | Berfungsi penuh (dev) | DP, pelunasan parsial/penuh, laporan terpisah; Operations, PhaseSeven, CafeDay. |
| Saldo titipan | Berfungsi penuh (dev) | Setor/tarik/kembalian, bayar kombinasi, refund, kewajiban dan rekonsiliasi; Wallet, MixedPayment, CafeDay. |
| Shift | Berfungsi penuh (dev) | Modal awal, mutasi, penerimaan, expense/refund dan pergantian; Operations, CafeDay, DashboardReport. |
| Pegawai/absensi | Berfungsi penuh (dev) | PIN hashed, role, log, check-in/out, onboarding; AuditFeatures, Operations, OnboardingPrinter, SessionGuard. |
| Hak akses | Berfungsi penuh (dev) | Owner/Supervisor/Kasir, epoch sesi, tindakan async/restore/import/export; SessionGuard API 35. Periksa di klien. |
| Printer | Memerlukan pengujian fisik | Payload ESC/POS dan teks 32/48 kolom, logo, tiket tanpa harga lulus unit. Bluetooth disconnect/pairing/cetak nyata pending. |
| Backup/restore | Berfungsi sebagian verifikasi | AES-GCM, salah sandi/rusak, AtomicFile, Room legacy/restart, transaksi rollback dan SQLite limit lulus; perangkat, upgrade APK lama dan folder harian pending. |
| Multi-outlet lokal | Berfungsi penuh (dev) | Isolasi lokal, switch/pembatasan, laporan dan backup; Outlet, StoreSections, Wallet. Bukan sinkronisasi lintas perangkat. |
| Import/export | Berfungsi sebagian verifikasi | CSV 6/16/17/18 kolom, katalog lengkap dan pelanggan; XLSX numerik, PDF layout lulus; native PDF pending. |
| Barcode | Memerlukan pengujian fisik | Lookup kode exact dan bahan tersembunyi lulus; scanner mode keyboard nyata pending. |
| Pengaturan | Berfungsi penuh (dev) | Profil, fitur, diskon, outlet, meja, onboarding dan backup; render, model, role dan recovery. |

Tidak ada bagian yang dinyatakan "lulus klien". Daftar perangkat dan UAT: DEVICE_CHECKLIST dan UAT. Bug/restriksi yang masih ada dicatat di BUG_TRACKER.
