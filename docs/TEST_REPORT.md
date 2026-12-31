# Test report

## Baseline 1.4.3 QA
Build config dan branch diperiksa, source memuat 64 metode @Test di suite unit baseline dan 3 metode @Test di suite render tablet opsional. Jumlah tersebut hasil inspeksi, bukan hasil eksekusi. Riwayat pengujian versi sebelumnya terdapat di FASE-7-8.md dan UJI-FASE-9.5.md.

## Milestone awal Fase 10
- Tambah ProductionCapacityTest: resep bersama, komponen paket, reservasi, pembayaran/refund, tanpa stok terukur, bahan nonaktif, HPP kosong dan snapshot harga modal.
- Kotlin JVM 2.1.10 + serialization 1.8.0 + JUnit 4.13.2 (versi sama dengan proyek): **29/29 lulus**. Suites ProductionCapacity, CashierCatalog, Catalog, DiscountPreset, Kitchen, PhaseNine, StoreSections, PhaseSeven. Mengompilasi source domain asli; Reports.kt disalin bagian murni JVM (PDF Android dikecualikan). Eksekusi JUnit 0,829 detik; bukan benchmark perangkat.
- Android Gradle build / lint / render / Room / migrasi: belum dijalankan pada sesi ini.
- Perangkat LDPlayer, printer Bluetooth dan scanner: [?] perlu pengujian fisik.
- UAT klien: [?] belum dilaksanakan.

## Fase 10 · build QA setelah reset
- `testQaUnitTest assembleQa` berhasil menghasilkan APK dan hasil JUnit **70 tes, 0 gagal, 0 error, 0 skip** (18 suite). JDK 21 penuh, Android SDK 35, Gradle 8.10.2. Percobaan awal gagal karena Java sistem hanya JRE; diperbaiki dengan JDK penuh.
- MixedPaymentTest 3 kasus: kombinasi Cash+QRIS, saldo + kembalian titipan, validasi dan restore. ReportScaleTest 1 kasus: 10.000 transaksi / 3 miliar unit bahan, ekspor angka dan refund.
- SessionGuardTest tersedia di suite Robolectric opsional; belum dijalankan.
- `lintQa` berhasil, 0 error dan 10 warning. Build keseluruhan berhasil dalam 3m 32s. Build bukan bukti printer, emulator LDPlayer atau UAT.

## Kandidat 1.5.0 QA (versionCode 11)
- Gradle testQaUnitTest assembleQa lintQa: **BUILD SUCCESSFUL**, 85 tes, 0 gagal, 0 error, 0 skip, 25 suite. Lint 0 error/10 warning (versi dependency, KAPT, konfigurasi ikon/backup).
- Lint sempat menolak BigInteger.longValueExact (API 31); diganti konversi aman setelah pengecekan range, kompatibel API 26.
- SessionGuardTest Robolectric API 35: 1/1 lulus pada milestone sebelumnya.
- CafeDayTest: omzet tagihan Rp199.300, refund Rp25.000, penjualan bersih Rp174.300; penerimaan cash Rp130.300 dan QRIS Rp44.000; HPP Rp38.500, pengeluaran Rp5.000, estimasi hasil Rp130.800; laci Rp225.300, piutang dan saldo akhir Rp0. Stok susu 1.850 ml, fries 6, air 10; backup/restore model sama.
- Favorit/ranking, modifier dan harga grosir, split total+tabel, merge, konversi stok, overflow HPP, laporan, onboarding, struk ESC/POS 58/80 dan regresi sebelumnya lulus.
- APK internal package id.ombra.pos.qa, 1.5.0-qa, versionCode 11, SHA-256 80fc680d80b8ead3b424c14ad03b517fb9cca647490317cfa29b8e14994fe8aa, size 9.907.628 bytes.
- Sertifikat QA baru berbeda dari QA 1.4.3. Tidak boleh menghapus aplikasi lama. Signing produksi belum tersedia.
- Render 7 konfigurasi, LedgerRecoveryTest, LedgerPerformanceTest, ReportPdfTest sedang berjalan. Hasil belum dinyatakan lulus.

## Kandidat 2.0.0 QA (versionCode 12) · verifikasi awal
- testQaUnitTest assembleQa lintQa assembleRelease: **BUILD SUCCESSFUL**, 88/88 unit tests (27 suite), 0 gagal/error/skip; lint 0 error/9 warning. Release menghasilkan APK unsigned (bukan rilis produksi, tidak dibagikan sebagai installer).
- AuditFinalTest lulus: cegah edit resep pada split terkunci, satuan tetap, undo divalidasi stok, bahan tersembunyi dan paket nonaktif ditolak oleh model.
- PdfLayoutTest lulus: pagination, panjang baris, heading dan nominal. ReportPdfTest native pada suite awal gagal dengan "document is closed!" saat Android PdfDocument.startPage di Robolectric. Belum ada PDF native perangkat; capability probe dan checklist fisik tetap diperlukan.
- Suite Robolectric awal: 10 lulus, 1 gagal (native PDF), 7 konfigurasi render, 1 sesi, 1 Room/recovery, 1 performa. Screenshot diperiksa visual: Kasir 960/1024/1280/1366/1920, portrait dan font 1,5 pada hdpi; dialog tunai/QRIS/kombinasi/split/modifier/struk, laporan, serta 12 layar operasional. Tidak terlihat kontrol utama terpotong; layout font besar memerlukan scroll keranjang. Perbaikan lanjutan: indikator laporan dipisah kolom, pesan QRIS kosong lebih netral.
- Dataset sintetis Room API 35 (Robolectric cloud/JVM, bukan tablet fisik): load 201/120/178 ms, pay+persist 44/61/158 ms, report 90/121/212 ms, XLSX 54/64/88 ms, backup 1274/1099/1300 ms, restore 1074/1120/1241 ms, untuk 1k/5k/10k. Heap checkpoint sekitar 103/318/420 MB (termasuk runtime uji; bukan peak/device). Untuk report 10k yang memakan 212 ms, kalkulasi akan dipindah dari main UI thread. Belum ada bukti waktu perangkat fisik.

## Verifikasi akhir 2.0.0 QA — 31 Desember 2026
**READY FOR FINAL VERIFICATION** (bukan Production Ready).

- Build: testQaUnitTest assembleQa lintQa assembleRelease — BUILD SUCCESSFUL (1m 52s). Unit: **88 lulus / 0 gagal / 0 skip** dalam 27 suite. Lint QA: **0 error, 9 warning** (versi dependency/AGP, KAPT dan anotasi ikon lama; tidak melakukan upgrade dependency tanpa kebutuhan).
- Run konfirmasi API 35 Robolectric: **11 lulus / 0 gagal / 1 skip** dari 12 tes. 7 render, 1 sesi pegawai, 2 Room/recovery, 1 performance lulus. Skip ReportPdfTest karena probe native PdfDocument mandiri gagal (document is closed!), bukan karena tes fungsi app dihapus. PdfLayoutTest lulus unit. PDF asli harus diuji pada Android. TOTAL **99 lulus, 0 gagal, 1 skip**.
- Storage-full: PRAGMA max_page_count awal tidak berlaku pada koneksi writer. Ulangi dengan koneksi/transaction pinned non-WAL; SQLiteFull menyebabkan auto-rollback, outer rollback dapat melaporkan transaction inactive. Tangkap write failure sebelum rollback luar dan pastikan data lama tetap sama. Uji akhir lulus, juga fixture Room bagian lama, restart, file rusak, sandi salah, AtomicFile dan recovery.
- Dataset 1k/5k/10k transaksi Room dua run final lulus. Pada 10k, load 196–324 ms, pembayaran + persist 169–379 ms, hitung laporan 190–298 ms, XLSX 54–85 ms, backup 970–1.522 ms dan restore 1.254–1.306 ms. Komputasi laporan berjalan di background; ekspor menangkap snapshot periode/sesi. Detail dan heap pada PERFORMANCE.md. Ini pengukuran cloud/JVM, bukan SLA/RAM tablet.
- Render konfigurasi mdpi: 960×600, 1024×600, 1280×800, 1366×768, 1920×1080, 800×1280 portrait; hdpi 1440×900 (960×600 dp) dengan skala font 1,5. Inspeksi screenshot final: Kasir, 6 dialog, dashboard pemilik, setting/produk/inventori/pelanggan/dapur/meja/pegawai/shift/riwayat/open bill/pengeluaran/onboarding. Kontrol utama terlihat, layout font besar scroll, dashboard background selesai memuat. Preview visual terpisah Ombra-POS-2.0-QA-Preview.pdf (bukan ekspor PDF aplikasi).
- APK QA: id.ombra.pos.qa, 2.0.0-qa, versionCode 12, minSdk 26. apksigner v2 dan zipalign berhasil. SHA256 cc4c5c75167130c481c9c4be4e527d7835fb86f69265863514b15b4945ca3c0d; 10.668.711 bytes. Sertifikat debug 178b96ed10960acccc6211981706ae339a7a9d97b5441db39aad538de8708760 berbeda dari QA 1.4.3 b486d009e5efa9ae79a306a2247119f74562187f5f5c41071b8d8449b7555d11. Gunakan instance baru jika mismatch; jangan uninstall.
- APK release id.ombra.pos, 2.0.0, versionCode 12 berhasil dibangun unsigned. Sertifikat produksi asli tidak tersedia; APK unsigned tidak dibagikan sebagai updater.
- ADB tidak menemukan perangkat, KVM tidak tersedia. Uji Bluetooth/printer, scanner fisik, keyboard Android nyata, native PDF, upgrade APK dengan kunci asli dan UAT klien pending. Tidak mengklaim rilis produksi.
