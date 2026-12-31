# Roadmap Ombra POS v2.0

Branch pengembangan: `phase-7-8-continuation`. Baseline: 1.4.3 QA, 448b4f3.
Prioritas utama: keamanan data, angka transaksi, stok, lalu pengalaman pengguna.
Aplikasi Android Kotlin / Compose / Room, offline, QRIS statis, ESC/POS. Tidak ada server atau biaya langganan.

Arti status: [ ] belum, [~] sedang dikerjakan, [x] selesai dan terverifikasi, [!] terblokir, [?] menunggu perangkat/keputusan klien.

| Subfase | Status | Kriteria selesai |
|---|---|---|
| 10A audit | [x] | Seluruh alur 28 kelompok, feature matrix, bug kritis/tinggi ditangani dan regresi nyata |
| 10B kasir/pesanan | [x] | Favorit, terlaris, modifier, split bill, Cash+QRIS, transaksi ganda, dapur, refund, meja |
| 10C persediaan/resep | [x] | HPP/resep, konversi, mutasi, opname, waste, kapasitas, retur, snapshot historis |
| 10D laporan | [?] | Omzet vs kas/piutang/saldo, laba, tren, perbandingan, PDF/XLSX responsif |
| 10E keamanan/data | [x] | PIN/izin, audit aktivitas, backup/restore atomik, migrasi dan pemulihan |
| 10F UI/UX | [x] | Inspeksi visual seluruh halaman; ukuran 960×600, 1024×600, 1280×800, 1366×768, 1920×1080, portrait/density/font |
| 10G QA | [x] | Unit, integrasi, UI, regresi, lint, build, migrasi, kondisi ekstrem, QA APK |
| 11A simulasi | [x] | Simulasi satu shift lengkap dengan rekonsiliasi kas, pembayaran, piutang, saldo, retur, stok |
| 11B performa | [x] | Pengukuran dataset 1k, 5k, 10k transaksi; optimasi berdasarkan angka |
| 11C perangkat/printer | [?] | Inspeksi dan pengujian dev; checklist fisik 58/80 mm, barcode, orientasi/keyboard |
| 11D backup/recovery | [?] | Recovery, sandi salah, file rusak, backup v lama, migrasi dan upgrade tanpa hilang data |
| 11E produksi | [x] | QA terpisah, onboarding, versi, permission, tanpa dummy/debug sensitif |
| 11F rilis/dokumentasi | [?] | Panduan lengkap, APK QA, APK produksi hanya dengan signing asli, changelog dan keterbatasan |
| 11G UAT | [?] | Dokumen uji klien lengkap, pembuktian hasil aktual dan persetujuan nyata |

Jangan mengubah main, force push, mengganti signing key, atau menghapus data.
Tandai READY FOR FINAL VERIFICATION apabila development selesai tetapi persyaratan perangkat, signing atau UAT belum lulus.

Status [x] pada tahap 10B, 10C, 11A adalah development/tes regresi yang lulus; pengujian endpoint fisik dan persetujuan pengguna tetap pending.

**READY FOR FINAL VERIFICATION**: 9/14 subfase terverifikasi penuh pada development. Lima lainnya memiliki komponen akhir yang memerlukan Android/perangkat fisik, signing asli atau persetujuan klien. Implementasi dan pengujian yang tersedia di lingkungan development telah ditangani, laporan keterbatasan terpisah. Bukan PRODUCTION READY.
