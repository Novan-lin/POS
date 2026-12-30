# Bug tracker / risiko audit

| ID | Prioritas | Status | Temuan / reproduksi / tindakan |
|---|---|---|---|
| A10-001 | Tinggi | [x] | Akumulasi bahan kini Long (tampil sebagai bilangan, XLSX tetap numerik). Regresi 10.000 transaksi 300.000 unit per transaksi memberi 3 miliar unit, termasuk refund, lulus. HPP/estimasi laba overflow juga ditandai batas nominal, tidak wrap; regresi ekstrem lulus. |
| A10-002 | Tinggi | [x] | Settlement Cash+QRIS atomik melalui metode Kombinasi, direkonsiliasi per metode termasuk saldo titipan, kembalian, refund, struk dan backup. 3 regresi lulus; runtime Android/UAT belum diuji. |
| A10-003 | Tinggi | [x] | Epoch sesi pada Register, login/logout, edit antre, callback, PIN, import/export, restore dan logo. SessionGuardTest Robolectric lulus: tindakan asinkron sesi lama tidak berjalan atas pegawai baru. |
| A10-004 | Tinggi | [?] | Pembaruan produksi dan backup Room versi lama belum diuji melalui perangkat. Gunakan data dummy, jangan uninstall ketika signature berbeda. |
| A10-005 | Sedang | [x] | README build memakai testQaUnitTest assembleQa lintQa dan QA terpisah; panduan upgrade tidak uninstall. |
| A10-006 | Sedang | [x] | Detail Produk memisahkan terjual/refund/unit neto/bruto neto; ranking dan HPP historis diuji. |
| A10-007 | Sedang | [~] | Ledger.save pada 10k: 158 ms (cloud Robolectric), report 212 ms. Pindahkan komputasi laporan ke worker; tidak ada rewrite schema tanpa bukti kebutuhan. |

| A10-008 | Tinggi | [x] | Perubahan komposisi produk/paket yang dipakai split terkunci ditolak; perubahan biaya tetap diperbolehkan dan snapshot lama tetap. AuditFinalTest lulus. |
| A10-009 | Tinggi | [?] | Sertifikat debug QA 1.4.3 berbeda dengan build cloud. Gunakan instance uji baru dan backup; produksi hanya dengan signing asli. |

Temuan yang belum diuji diberi status [ ] atau [?], bukan dinyatakan sudah diperbaiki.
