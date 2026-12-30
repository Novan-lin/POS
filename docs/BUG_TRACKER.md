# Bug tracker / risiko audit

| ID | Prioritas | Status | Temuan / reproduksi / tindakan |
|---|---|---|---|
| A10-001 | Tinggi | [ ] | Audit overflow nominal/HPP dan pemakaian bahan. Reports menghitung total pemakaian bahan dengan Int; 10.000 transaksi sintetis dengan 300.000 unit bahan per transaksi dapat melampaui Int.MAX_VALUE. Tambah tes; gunakan jumlah lebar dan pastikan angka di UI/PDF/XLSX tidak dianggap rupiah. |
| A10-002 | Tinggi | [ ] | Settlement Cash+QRIS belum ada. Store.pay hanya menerima Cash/QRIS/Saldo/Kasbon; jangan mengakali dengan dua invoice. Tambah metode atomik, rekonsiliasi, struk, refund, validasi backup, laporan, UI dan tes. |
| A10-003 | Tinggi | [ ] | Audit perubahan peran/login selama tindakan asinkron. Register.persist memverifikasi outlet tetapi tidak snapshot sesi pegawai. Reproduksi dengan edit tertunda dan logout; pastikan callback tidak menulis sebagai akun lain. |
| A10-004 | Tinggi | [?] | Pembaruan produksi dan backup Room versi lama belum diuji melalui perangkat. Gunakan data dummy, jangan uninstall ketika signature berbeda. |
| A10-005 | Sedang | [ ] | README masih menyarankan testDebugUnitTest dan menyebut debug package sama dengan produksi, padahal tester harus pakai variant QA terpisah; rapikan saat release docs. |
| A10-006 | Sedang | [ ] | Laporan Detail Produk memakai penjualan bruto saja. Tambah tampilan terlaris/kurang laku dan retur secara jelas, pertahankan nilai historis HPP. |
| A10-007 | Sedang | [ ] | Review data besar, Ledger.save menulis seluruh section sejarah setiap penjualan; ukur dulu pada 1k/5k/10k, jangan mengganti schema tanpa uji migrasi. |

Ini backlog inspeksi kode awal. Temuan yang belum dijalankan diberi status [ ], bukan dinyatakan sudah diperbaiki.
