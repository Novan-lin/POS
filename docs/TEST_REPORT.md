# Test report

## Baseline 1.4.3 QA
Build config dan branch diperiksa, source memuat 64 metode @Test di suite unit baseline dan 3 metode @Test di suite render tablet opsional. Jumlah tersebut hasil inspeksi, bukan hasil eksekusi. Riwayat pengujian versi sebelumnya terdapat di FASE-7-8.md dan UJI-FASE-9.5.md.

## Milestone awal Fase 10
- Tambah ProductionCapacityTest: resep bersama, komponen paket, reservasi, pembayaran/refund, tanpa stok terukur, bahan nonaktif, HPP kosong dan snapshot harga modal.
- Kotlin JVM 2.1.10 + serialization 1.8.0 + JUnit 4.13.2 (versi sama dengan proyek): **29/29 lulus**. Suites ProductionCapacity, CashierCatalog, Catalog, DiscountPreset, Kitchen, PhaseNine, StoreSections, PhaseSeven. Mengompilasi source domain asli; Reports.kt disalin bagian murni JVM (PDF Android dikecualikan). Eksekusi JUnit 0,829 detik; bukan benchmark perangkat.
- Android Gradle build / lint / render / Room / migrasi: belum dijalankan pada sesi ini.
- Perangkat LDPlayer, printer Bluetooth dan scanner: [?] perlu pengujian fisik.
- UAT klien: [?] belum dilaksanakan.
