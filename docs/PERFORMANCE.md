# Pengukuran performa Fase 11B

Lingkungan: JDK 21, Android API 35 melalui Robolectric 4.14.1, Room SQLite file terisolasi pada komputer development cloud. 50 produk dan 1.000/5.000/10.000 transaksi sintetis per dataset; tidak ada transaksi pengguna. Jalankan ulang LedgerPerformanceTest dengan -PtabletPreview testQaUnitTest --tests '*LedgerPerformanceTest'. Angka merupakan satu run terukur, bukan SLA atau benchmark tablet fisik.

| Transaksi | Load Room (ms) | Cari 100× (ms) | Bayar + simpan (ms) | Filter riwayat 100× (ms) | Hitung laporan (ms) | XLSX (ms) | Layout PDF (ms) | Backup (ms) | Restore+validasi (ms) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1.000 | 298 | 31 | 60 | 22 | 114 | 58 | 46 | 1.025 | 1.003 |
| 5.000 | 80 | 2 | 84 | 22 | 102 | 57 | 53 | 979 | 1.078 |
| 10.000 | 324 | <1 | 379 | 36 | 298 | 85 | 114 | 970 | 1.306 |

Database termasuk WAL/SHM pada saat pengukuran: sekitar 1,76 MB / 8,36 MB / 16,63 MB. Heap JVM saat checkpoint: sekitar 102 MB / 143 MB / 378 MB. Termasuk runtime dan objek pengujian; bukan peak memory atau konsumsi RAM Android tablet. Hasil nonmonotonik karena warmup JVM, caching dan konkurensi render. Seluruh dataset memverifikasi ukuran histori, total rupiah laporan, transaksi tersimpan dan backup/restore.

Optimasi berdasarkan pengukuran: hitung laporan di Dispatchers.Default supaya main thread tidak tertahan, ekspor memakai snapshot periode, mutasi bahan/shift/wallet diagregasi satu pass, dan keranjang tetap tidak menulis ulang histori. Skema Room tidak diubah karena belum ada bukti bottleneck nyata yang memerlukan migrasi. Pembayaran 10k masih <0,4 detik pada run ini. Uji tablet target dan profiler perangkat sebelum klaim performa produksi.

Layout PDF mengukur pagination/word wrapping murni; native PdfDocument pada Robolectric tidak tersedia. Cetak file PDF aktual perlu uji Android. CSV mentah: [PERFORMANCE.csv](PERFORMANCE.csv).

## Run konfirmasi
| Transaksi | Load Room (ms) | Bayar + simpan (ms) | Laporan (ms) | XLSX (ms) | Layout PDF (ms) | Backup (ms) | Restore (ms) |
|---:|---:|---:|---:|---:|---:|---:|---:|
| 1.000 | 185 | 70 | 152 | 54 | 65 | 996 | 1.122 |
| 5.000 | 121 | 108 | 150 | 63 | 72 | 984 | 1.406 |
| 10.000 | 196 | 169 | 190 | 54 | 211 | 1.522 | 1.254 |

Heap checkpoint run konfirmasi sekitar 99/191/533 MB, dengan runtime dan pengujian paralel. Angka lebih bervariasi antara run; jangan diterjemahkan langsung menjadi konsumsi RAM tablet. CSV: [PERFORMANCE-RECHECK.csv](PERFORMANCE-RECHECK.csv).
