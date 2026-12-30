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
| 8 | Multi-outlet | Implementasi lokal awal; pemisahan data dan backup diuji JVM, UI/Room masih perlu tes Android |
| 9 | Stok produk | Ada; cek reservasi, penjualan, refund |
| 10 | Bahan baku & resep | Ada; cek HPP dan stok bersama |
| 11 | Ekspor produk | CSV lengkap termasuk bahan, resep, paket, pajak, grosir, status, kedaluwarsa |
| 12 | Upload produk dengan templat | Templat lengkap dan lama, validasi referensi dan rollback |
| 13 | Upload pelanggan dengan templat | Ada; audit validasi dan duplikasi |
| 14 | Diskon | Diskon manual serta master preset Owner; uji snapshot dan kombinasi membership |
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
| 33 | Pengingat kedaluwarsa | Peringatan 7 hari dan lewat tanggal pada Kasir dan Inventori |
| 34 | Harga grosir | Ada; uji ambang jumlah, pajak, diskon |

## Tambahan: saldo titipan pelanggan (implementasi awal di branch)

- Aktifkan Saldo titipan pada Pengaturan > Fitur, layanan dan pembayaran (rilis lama perlu mengaktifkan secara eksplisit).
- Semua pelanggan terdaftar: simpan sebagian/seluruh kembalian, setor tunai, tarik saldo oleh Owner/Supervisor, riwayat mutasi, bayar penuh dengan saldo atau kombinasi Cash/QRIS. Kasbon tetap berbeda dari saldo. Refund saldo otomatis kembali ke pelanggan; titipan kembalian tidak ikut dihapus saat refund.
- Buku mutasi berseri dengan ID transaksi; perubahan transaksi dan mutasi saldo disimpan dalam satu Store melalui transaksi Room yang sudah ada. Saldo adalah kewajiban, bukan omzet; kas masuk/keluar dari titipan masuk rekonsiliasi shift dan laporan penerimaan kas. Uji transaksi ganda, izin tarik, saldo kurang, refund dan backup.
- Uji JVM (Kotlin 1.9.24 + serialization 1.6.2 yang disertakan Gradle, bukan versi Android project) menjalankan sumber model, operasi, pelanggan, laporan serta fungsi murni backup/receipt/CSV dengan JUnit: 27/27 lulus pada implementasi awal. Build Android Gradle penuh belum berhasil karena plugin Android 8.8.2 tidak dapat di-resolve oleh Gradle di lingkungan ini. Belum ada APK baru. UI Compose, update APK lama, LDPlayer/printer/scanner fisik belum diuji. Ulangi suite penuh dari Gradle saat build environment tersedia.

## Tambahan: multi-outlet lokal (implementasi awal)

- Owner dapat menambah outlet dari Pengaturan > Outlet dan berpindah setelah menutup shift serta menyimpan atau mengosongkan keranjang. Outlet baru dimulai kosong dengan PIN Owner yang sama, aturan awal dari outlet pembuat, dan data operasional terpisah; login kembali setelah pindah. Label outlet aktif terlihat di header. Ringkasan penjualan hari ini per outlet dan total tersedia untuk Owner.
- Data lama otomatis menjadi Outlet utama. Daftar outlet lain disimpan dalam section SQLite terpisah melalui transaksi Room yang sama, sehingga mengubah keranjang tidak menulis ulang sejarah outlet lain. Backup manual/harian mencakup seluruh outlet; pemulihan file satu outlet ditolak jika perangkat sudah multi-outlet. Belum ada sinkronisasi lintas perangkat, server atau biaya langganan.
- `OutletTest` menambah 2 kasus isolasi stok, penjualan, pelanggan, saldo, backup terenkripsi semua outlet, izin, guard shift/keranjang, kompatibilitas data lama dan serialisasi. Suite JVM sekarang 29/29 lulus; pengujian perangkat serta kode penyimpanan Room masih belum dilakukan. Gradle ditingkatkan dengan SDK 35, JDK 21, Gradle 8.10.2, proxy resmi lingkungan dan Java truststore sistem; build penuh sedang dicoba.

## Fase 8 · perbaikan awal UI dan laporan outlet

- Komponen umum: judul aksesibel, dialog adaptif hingga 560 dp, pasangan label/nilai dengan bobot dan jarak, tombol teks tengah, pilihan semantik/area sentuh 48 dp. Header menata judul/identitas outlet, tombol shift dan kunci; layout sempit atau font besar memilih mode keranjang tunggal.
- Produk: pencarian mengambil lebar penuh pada layar sempit, aksi CSV/tambah turun ke baris sendiri; tabel ringkas pada font besar. Kedaluwarsa mendapat peringatan berlabel di kasir dan inventori untuk manager. Pelanggan: total saldo titipan ditampilkan sesuai filter.
- Owner dapat melihat dan mengekspor ringkasan semua outlet untuk periode laporan; laporan aktif dan struk menyertakan identitas outlet. Supervisor tetap hanya melihat outlet aktif. Uji tambahan pembayaran saldo+Cash, refund dan rekonsiliasi shift; verifikasi total dua outlet.
- Masih perlu tes UI langsung pada lebar 320/360/720/840/1090 dp, tablet landscape, font besar, form dengan keyboard aktif, printer dan scanner; jangan mengklaim sudah diuji perangkat jika belum.

## Audit tambahan dan APK QA

- Katalog lengkap dapat diekspor dan diimpor ke outlet kosong menggunakan templat versi lengkap. Templat lama tetap diterima. Referensi bahan/resep/bundel divalidasi mendahului penyimpanan; produk ganda ditolak tanpa mengubah data aktif. Escape field pembuka formula spreadsheet, delimiter dan tanda kutip.
- Kelola preset diskon persen/nominal oleh Owner, kasir dapat memilih preset lalu konfirmasi; perubahan preset tidak mengubah riwayat.
- Tambah uji barcode dan batas tujuh hari kedaluwarsa, absensi, status dapur yang stale, survei tidak ganda, isi struk, pembayaran kombinasi Cash/saldo, format penyimpanan lama dan baru. Wallet/outlet besar disimpan di section terpisah, bukan ditulis ulang ketika mengetuk keranjang.
- `assembleQa` menghasilkan aplikasi dengan package `id.ombra.pos.qa`, terpisah dari produksi. Provider laporan memakai application ID aktual. Gunakan daftar [UJI-FASE-7-8.md](UJI-FASE-7-8.md) untuk pengujian langsung. Cloud ini tidak memiliki perangkat Android yang terhubung atau KVM.

## Checkpoint berikutnya

1. Pastikan branch ini digunakan, cek `main` terbaru dan jangan timpa perubahan lain. Jalankan Gradle build/unit tests/lint. Uji checkout Saldo & UI pelanggan menggunakan emulator terpisah dengan data dummy. Perbaiki setiap kegagalan. Jangan nyatakan rilis.
2. Verifikasi multi-outlet: kode lokal awal sudah ada. Uji pindah outlet di Android, restart aplikasi, penyimpanan Room, backup/restore, permission, laporan dan stok terpisah. Pastikan data lama utuh. Jangan tambahkan sinkronisasi lintas perangkat tanpa persetujuan dan spesifikasi.
3. Audit 34 fitur berdasarkan kode dan skenario UJI-1.2.md, perluas tes regresi sesuai hasil. Periksa impor/ekspor lanjutan yang sudah ada dan pengingat kedaluwarsa. Fase 8 rapikan UI tiap halaman, responsif landscape tablet/layar kecil/font besar, aksesibilitas dan feedback.
4. Jalankan full build, regression, QA device yang tersedia. Bila signing key lama tidak tersedia, berikan source dan hasil uji, jangan distribusikan APK yang tidak bisa memperbarui aplikasi lama. Jangan menimpa `main` atau rilis yang sudah terpasang tanpa validasi.

## Hasil otomatis 30 Desember 2026

- `testQaUnitTest assembleQa` — **BUILD SUCCESSFUL; 36 tes, 0 gagal, 0 error, 0 skip**, seluruh sumber Kotlin/Compose dan Room dikompilasi. APK QA diverifikasi oleh apksigner, package `id.ombra.pos.qa` (bukan paket produksi), versi `1.2.1-qa`, ukuran sekitar 9,8 MiB. SHA-256 `d9004830510fba62c7bae03248e64f9767700c9719f29e8bfb4c48186be55c8a`.
- Cakupan logika: checkout Cash/QRIS, invoice ganda, pajak/layanan/grosir/diskon, paket/resep/reservasi/refund, laporan/ekspor XLSX, PIN/absensi/shift, membership/poin, kasbon/DP/pelunasan, survei, barcode/kedaluwarsa, status antrean/dapur, teks struk, CSV lengkap dan lama, isolasi outlet, saldo titipan dan backup/format data lama.
- Semua 34 fitur checklist memiliki jalur implementasi di source; **ini bukan hasil uji langsung 34 fitur pada perangkat**. ADB tidak menemukan perangkat, cloud tidak memiliki KVM. Skenario UI runtime, Android Room pada perangkat, printer 58/80 mm, scanner fisik, upgrade versi produksi bertanda tangan asli dan pemulihan aktual masih menunggu emulator/perangkat. Gunakan APK QA terpisah dengan data uji.
- `main` dan APK rilis 1.2.1 tetap tidak berubah; signing key produksi asli tidak tersedia di checkout ini. Lakukan build/tanda tangan produksi menggunakan kunci yang sama hanya setelah QA. Tidak ada data produksi yang diakses atau diubah.

- `lintQa` berhasil: 0 error, 7 warning (versi dependensi/AGP, Kapt/KSP, aturan ekstraksi data, ikon aplikasi). Tidak meng-upgrade dependency atau mengubah konfigurasi rilis yang telah ada hanya untuk menghilangkan warning. Pengujian fisik tetap tertunda.

## 1.3.0-qa · Meja dan diskon

- `testQaUnitTest assembleQa lintQa` berhasil. 44 tes lulus, termasuk 8 tes baru pada TablesTest. Lint menghasilkan 0 error dan 3 peringatan terkait pengaturan backup Android, KAPT dan ikon aplikasi.
- APK uji `id.ombra.pos.qa` sudah diverifikasi melalui apksigner dan zipalign. SHA-256 `039350a98b127b80731fca607730950d3891d056471fa98913ff232dcd775d9a`.
- Skenario perangkat di UJI-FASE-7-8.md masih perlu dijalankan. Belum ada hasil runtime LDPlayer, printer, pemindai atau skrip Windows. Rilis utama tetap 1.2.1.
