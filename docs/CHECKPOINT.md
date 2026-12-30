# Checkpoint
- Fase terakhir: 10. Audit, kasir/pesanan, persediaan, laporan, keamanan dan QA sedang berjalan.
- Baseline awal: `448b4f327477189dc6790147a0af243201b7da2d` (QA 1.4.3, versionCode 10). Commit fase 10 awal yang sudah diverifikasi: `d9510580bbb4ddda3f4e2ffc750dfdd6805aaf96`.
- Milestone terkini: kombinasi Cash+QRIS satu invoice, saldo/kembalian dan refund per metode; estimasi porsi/HPP; akumulasi bahan Long; guard epoch sesi pegawai; UAT 26 kasus. Lihat PROGRESS, FEATURE_MATRIX, BUG_TRACKER.
- File utama: Model, Checkout, Settings, Reports, Storage, Team, Transfer, Export, Manage, tes MixedPayment/ReportScale/ProductionCapacity. UI perangkat belum diverifikasi.
- Hasil: `testQaUnitTest assembleQa lintQa` BUILD SUCCESSFUL, 70/70 unit test, 0 error lint dan 10 warning. SessionGuardTest di suite opsional Robolectric belum dijalankan.
- Berikutnya: jalankan Robolectric guard dan render; lanjut favorit/terlaris, modifier (harga dan bahan), split bill, konversi, laporan dan recovery. Perlu pengujian seluruh 10–11; jangan mulai dari awal.
- APK build internal milestone ini belum menjadi distribusi baru. APK QA 1.4.3 di repo bertanda tangan debug berbeda dari build cloud; untuk QA terbaru gunakan instance terpisah bila signature berbeda, backup dahulu, jangan uninstall. Signing produksi asli belum tersedia. Main tidak diubah.
- Progres 0/14 subfase sepenuhnya selesai dan terverifikasi; beberapa milestone sudah lulus unit/build/lint. Lakukan penghitungan ulang hanya ketika seluruh kriteria subfase tercapai.
