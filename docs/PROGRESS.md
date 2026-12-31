# Progres Ombra POS v2.0

## 31 Desember 2026 (WIB)
- [x] Baseline branch 448b4f3, versi 1.4.3, versionCode 10; source dan dokumentasi diambil, branch main tidak diubah.
- [x] Audit awal peta modul, PRD, README, cek QA package dan Install-QA.cmd.
- [x] Tujuh file dokumentasi progres awal dibuat.
- [~] 10A: feature matrix awal, prioritas finansial, data dan stok. Full audit/regression masih berjalan.
- [~] 10C: kapasitas produksi dan HPP resep/bundel dari komponen; tampil di Inventori. 2 tes baru lulus; total 29 tes JVM terarah lulus (Android dan UI belum dibangun).
- [ ] 10B, 10D–10G, 11A–11G: belum selesai.

Persentase penyelesaian subfase: **0/14 (0%)** karena belum satu pun subfase 10–11 selesai seluruhnya dan terverifikasi. Milestone awal di atas tidak disamakan dengan kelulusan subfase.

## Lanjutan setelah reset kuota
- [x] Android SDK 35, Build Tools 35, JDK 21 penuh dan Gradle 8.10.2 siap.
- [x] Cash+QRIS satu invoice; pembagian settlement, saldo/kembalian, shift/refund, struk dan aturan QRIS diuji dalam 3 regresi.
- [x] Perbaikan jumlah pemakaian bahan periode besar; 10.000 transaksi, 3 miliar unit, XLSX numerik dan retur.
- [~] Gate sesi pegawai mencegah callback/edit tertunda pada sesi berbeda; tes Android terarah tersedia, belum dieksekusi.
- [x] Dokumen UAT 26 kasus dibuat, belum ada persetujuan klien.
- [x] Android QA build, 70/70 unit test lulus (lihat TEST_REPORT); lint 0 error / 10 warning.

## Kandidat 1.5.0 QA
- [x] 10B: favorit/terlaris, konfigurasi modifier suhu/gula/ukuran/topping dengan harga/bahan dan snapshot, split bill dengan alokasi tepat, merge meja belum dibayar. Tes model/regresi lulus.
- [x] 10C: konversi kg/L ke g/ml tepat, waste/opname dan audit mutasi, estimasi porsi/HPP.
- [~] 10D: dashboard laba kotor/hasil operasional, perbandingan periode, ranking, jam ramai, overflow HPP, dan ekspor; PDF/native dan render sedang diuji.
- [~] 10E/11D: penjagaan sesi lulus Robolectric, validasi settlement, recovery AtomicFile, onboarding Owner dan kegagalan buka data; integrasi Room berikutnya.
- [x] 11A: simulasi hari kafe, 6 transaksi termasuk split metode/saldo/kasbon/refund, stok dan shift rekonsiliasi.
- [~] 10G: 85/85 tes unit, build QA dan lint berhasil. Suite Robolectric tambahan sedang berjalan.
- [?] 11G: dokumen UAT 26 kasus siap; belum ada persetujuan klien.
- [~] 11B–F: uji performa, render/perangkat, recovery, rilis dan dokumentasi berjalan.
Subfase selesai terverifikasi development: 3/14 (21%); fisik, signing dan UAT bukan bagian yang dianggap lulus.

## Verifikasi awal kandidat 2.0.0 (versionCode 12)
- [x] Audit dev, penjagaan resep split, undo aman, onboarding, 7 render tablet dan 12 layar operasional.
- [x] 88/88 unit, lint 0 error/9 warning, QA dan release unsigned build lulus.
- [x] Room legacy/recovery, sesi pegawai dan simulator performa 1k/5k/10k lulus.
- [~] PDF native tidak didukung oleh Robolectric awal; unit pagination lulus. Capability probe + perangkat fisik.
- [~] Pindahkan hitung laporan 212 ms (10k data) ke background; rerun semua tes. Uji sqlite full dan kandidat final.
- [?] Verifikasi printer/scanner/tablet target, upgrade signing asli, persetujuan klien.
7/14 subfase development terverifikasi penuh pada checkpoint ini; sisanya perlu hasil akhir atau perangkat.

## Penutupan development yang dapat dilakukan
- [x] 88 unit dan 11 Robolectric lulus, 0 gagal. 1 skip native PDF karena API simulasi tidak tersedia; unit layout PDF lulus.
- [x] Fixture Room legacy/restart, recovery salah sandi/rusak, atomic rollback dan batas halaman SQLite (fault injection) lulus.
- [x] Render 7 konfigurasi dan review visual, hitung laporan di background, ekspor snapshot.
- [x] QA 2.0.0-qa versionCode 12, lint nol error, build release unsigned, verifikasi signature QA/sha/zipalign. Installer QA dengan cap hash. Panduan, matrix, bug tracker, performance, checklist fisik, UAT tersedia.
- [?] Device nyata, native PDF, printer/scanner, upgrade signing asli, UAT klien dan approval rilis tetap diperlukan.
Status **READY FOR FINAL VERIFICATION**. 9/14 subfase terverifikasi penuh; 5 memiliki verifikasi akhir fisik/signing/UAT. Seluruh pekerjaan pengembangan yang tersedia pada lingkungan ini sudah ditangani. Main 1.2.1 tetap tidak diubah.
