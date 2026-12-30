# Bug tracker / risiko audit

| ID | Prioritas | Status | Temuan / reproduksi / tindakan |
|---|---|---|---|
| A10-001 | Tinggi | [~] | Akumulasi bahan kini Long (tampil sebagai bilangan, XLSX tetap numerik). Regresi 10.000 transaksi 300.000 unit per transaksi memberi 3 miliar unit, termasuk refund, lulus. Audit overflow HPP/nominal ekstrem masih terbuka. |
| A10-002 | Tinggi | [x] | Settlement Cash+QRIS atomik melalui metode Kombinasi, direkonsiliasi per metode termasuk saldo titipan, kembalian, refund, struk dan backup. 3 regresi lulus; runtime Android/UAT belum diuji. |
| A10-003 | Tinggi | [~] | Epoch sesi pada Register, login/logout, edit antre, callback, PIN, import/export, restore dan logo. Source Android terkompilasi; jalankan SessionGuardTest Robolectric untuk membuktikan regresi. |
| A10-004 | Tinggi | [?] | Pembaruan produksi dan backup Room versi lama belum diuji melalui perangkat. Gunakan data dummy, jangan uninstall ketika signature berbeda. |
| A10-005 | Sedang | [ ] | README masih menyarankan testDebugUnitTest dan menyebut debug package sama dengan produksi, padahal tester harus pakai variant QA terpisah; rapikan saat release docs. |
| A10-006 | Sedang | [ ] | Laporan Detail Produk memakai penjualan bruto saja. Tambah tampilan terlaris/kurang laku dan retur secara jelas, pertahankan nilai historis HPP. |
| A10-007 | Sedang | [ ] | Review data besar, Ledger.save menulis seluruh section sejarah setiap penjualan; ukur dulu pada 1k/5k/10k, jangan mengganti schema tanpa uji migrasi. |

Ini backlog inspeksi kode awal. Temuan yang belum dijalankan diberi status [ ], bukan dinyatakan sudah diperbaiki.
