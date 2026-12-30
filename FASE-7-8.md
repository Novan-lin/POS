# Fase 7–8 · Ombra POS

Baseline: `main` 6ca4f19 (1.2.1). Phase 7 is audit/business behavior; phase 8 is UI/UX/responsiveness. Prior functionality is not automatically marked accepted. New work is isolated in `phase-7-8-continuation` until it passes build and device checks. Do not install debug over production or delete user data. The original release APK must be signed with the existing key and versionCode incremented at final release.

## Checklist 34 fitur dari dua foto

| # | Fitur | Status awal / tindak lanjut |
|---|---|---|
| 1 | Kasir POS | Ada; regression payment, cart, open bill |
| 2 | QRIS | QRIS statis, konfirmasi merchant manual; test |
| 3 | Kasbon | Ada; test DP dan pelunasan |
| 4 | Cetak struk | Ada; test printer fisik 58/80 mm |
| 5 | Scan produk | Barcode keyboard; test scanner fisik |
| 6 | Laporan penjualan | Ada, tanpa batas langganan; uji filter dan ekspor |
| 7 | Tren penjualan | Ada; periksa grafik dan angka |
| 8 | Multi-outlet | Belum; rancang beberapa outlet lokal terpisah tanpa sinkronisasi server atau biaya |
| 9 | Stok produk | Ada; cek reservasi, penjualan, refund |
| 10 | Bahan baku & resep | Ada; cek HPP dan stok bersama |
| 11 | Ekspor produk | CSV dasar; audit apakah bidang lanjutan perlu ikut |
| 12 | Upload produk dengan templat | Ada; audit validasi dan round trip |
| 13 | Upload pelanggan dengan templat | Ada; audit validasi dan duplikasi |
| 14 | Diskon | Ada; uji nominal, persen, kombinasi membership |
| 15 | Pajak per produk | Ada; uji perhitungan |
| 16 | Tipe order | Dine In/Takeaway; audit setting |
| 17 | Kelola pegawai | Ada; audit akses dan PIN |
| 18 | Kelola pelanggan | Ada, diperbaiki 1.2.1; uji alur |
| 19 | Poin loyalitas | Ada; uji reservasi, refund, penukaran |
| 20 | Diskon membership | Ada; uji alur |
| 21 | Survei pelanggan | Ada; periksa alur dan laporan |
| 22 | Absensi pegawai | Ada; audit shift dan absensi |
| 23 | Ringkas struk | Ada; test cetak |
| 24 | Tiket dapur | Ada; test printer dan status |
| 25 | Catatan tambahan struk | Ada; uji pada cetak |
| 26 | Biaya layanan per tipe order | Ada; test perhitungan |
| 27 | Status order | Ada; tes edit pesanan dan nomor yang sama |
| 28 | DP kasbon | Ada; test pelunasan parsial/penuh |
| 29 | Nomor antrean | Ada; uji keunikan per tanggal/outlet |
| 30 | Label tipe pembayaran | Ada; tes struk |
| 31 | Logo usaha di struk | Ada; tes perangkat fisik |
| 32 | Kelola bundel | Ada; uji stok komponen |
| 33 | Pengingat kedaluwarsa | Peringatan stok/produk 7 hari di aplikasi; audit visibilitas |
| 34 | Harga grosir | Ada; uji ambang jumlah, pajak, diskon |

## Tambahan: saldo titipan pelanggan (implementasi awal di branch)

- Aktifkan Saldo titipan pada Pengaturan > Fitur, layanan dan pembayaran (rilis lama perlu mengaktifkan secara eksplisit).
- Semua pelanggan terdaftar: simpan sebagian/seluruh kembalian, setor tunai, tarik saldo oleh Owner/Supervisor, riwayat mutasi, bayar penuh dengan saldo atau kombinasi Cash/QRIS. Kasbon tetap berbeda dari saldo. Refund saldo otomatis kembali ke pelanggan; titipan kembalian tidak ikut dihapus saat refund.
- Buku mutasi berseri dengan ID transaksi; perubahan transaksi dan mutasi saldo disimpan dalam satu Store melalui transaksi Room yang sudah ada. Saldo adalah kewajiban, bukan omzet; kas masuk/keluar dari titipan masuk rekonsiliasi shift dan laporan penerimaan kas. Uji transaksi ganda, izin tarik, saldo kurang, refund dan backup.
- Uji JVM (Kotlin 1.9.24 + serialization 1.6.2 yang disertakan Gradle, bukan versi Android project) menjalankan sumber model, operasi, pelanggan, laporan serta fungsi murni backup/receipt/CSV dengan JUnit: 27/27 lulus pada implementasi awal. Build Android Gradle penuh belum berhasil karena plugin Android 8.8.2 tidak dapat di-resolve oleh Gradle di lingkungan ini. Belum ada APK baru. UI Compose, update APK lama, LDPlayer/printer/scanner fisik belum diuji. Ulangi suite penuh dari Gradle saat build environment tersedia.

## Checkpoint berikutnya

1. Pastikan branch ini digunakan, cek `main` terbaru dan jangan timpa perubahan lain. Jalankan Gradle build/unit tests/lint. Uji checkout Saldo & UI pelanggan menggunakan emulator terpisah dengan data dummy. Perbaiki setiap kegagalan. Jangan nyatakan rilis.
2. Multi-outlet: pertahankan data lama sebagai outlet awal dan identitas bisnis; pisahkan data transaksi, stok, shift, pelanggan, laporan dan backup per outlet secara lokal, pergantian outlet hanya oleh Owner. Jangan tambahkan sinkronisasi lintas perangkat tanpa persetujuan dan spesifikasi. Uji isolasi, restart, backup/restore dan tidak bocor antar outlet. Hindari menghapus data atau downgrade.
3. Audit 34 fitur berdasarkan kode dan skenario UJI-1.2.md, perluas tes regresi sesuai hasil. Periksa impor/ekspor lanjutan yang sudah ada dan pengingat kedaluwarsa. Fase 8 rapikan UI tiap halaman, responsif landscape tablet/layar kecil/font besar, aksesibilitas dan feedback.
4. Jalankan full build, regression, QA device yang tersedia. Bila signing key lama tidak tersedia, berikan source dan hasil uji, jangan distribusikan APK yang tidak bisa memperbarui aplikasi lama. Jangan menimpa `main` atau rilis yang sudah terpasang tanpa validasi.
