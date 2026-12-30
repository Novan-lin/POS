# Checkpoint

- Fase terakhir: 10, subfase 10A audit awal dan 10C kapasitas/HPP.
- Baseline awal terverifikasi dari GitHub: `448b4f327477189dc6790147a0af243201b7da2d` (1.4.3 QA, versionCode 10).
- Commit implementasi terakhir terverifikasi dari GitHub: `ec975dea417eb750e2274ffccd4dbfeef2f0c42b` (tree sama dengan commit lokal; 29 tes JVM model/regresi lulus). Main tetap 6ca4f19.
- Pekerjaan: dokumentasi 7 file, matriks audit dan backlog; implementasi awal estimasi porsi berdasarkan stok, reservasi Open Bill dan keranjang, serta HPP berbasis komponen saat ini. Tidak mengubah histori atau schema.
- File perubahan: `Model.kt`, `Manage.kt`, `ProductionCapacityTest.kt`, `docs/*.md`.
- Bug/pekerjaan belum selesai: lihat BUG_TRACKER.md dan ROADMAP.md. Favorit, modifier terstruktur, split bill, Cash+QRIS, konversi bahan, laporan, keamanan, UI, QA dan seluruh 11A–G masih harus ditangani.
- Tes: 29/29 JVM terarah lulus, termasuk 2 tes baru kapasitas/HPP. Android build/lint/UI belum dijalankan. Lihat TEST_REPORT.md.
- Langkah berikut: sinkronisasi head branch tanpa menimpa perubahan lain; siapkan Android SDK 35/build-tools, Gradle dan JDK 21. Jalankan baseline `./gradlew testQaUnitTest assembleQa lintQa`; tambah regresi dan perbaiki risiko A10-001/003, lanjut 10B pembayaran campuran atomik. Jangan ubah main. Setelah milestone stabil commit/push dan validasi remote.
- Kendala: cloud tidak menyediakan perangkat/printer fisik atau signing key produksi. Kuota Work/Codex lima jam tersisa 2% pada awal sesi; jadwal lanjutan sekitar 06.25 WIB. Jangan bypass kuota. APK QA 1.4.3 tetap rilis terakhir sampai build baru terverifikasi.
- Progres per subfase: 0/14 (0%); dua sedang berjalan, 12 belum selesai. Bukan estimasi persentase kesulitan.
