# Checklist perangkat dan produksi (pending physical verification)

Gunakan instance uji terisolasi dan backup luar perangkat. Jangan melakukan pembayaran QRIS nyata.

| ID | Pengujian | Bukti yang perlu dicatat |
|---|---|---|
| DEV-01 | LDPlayer dan tablet Android 8+; buka id.ombra.pos.qa | Versi Android, model, package, versionCode, sertifikat, APK SHA-256 |
| DEV-02 | Layar 960×600, 1024×600, 1280×800, 1366×768, 1920×1080, portrait, font/density besar | Screenshot Kasir, bayar, open bill, laporan, pengaturan |
| DEV-03 | Keyboard Android saat pencarian, harga, tanggal, modifier, PIN dan catatan | Tombol utama dan kursor terjangkau, tidak tumpang tindih |
| DEV-04 | Printer ESC/POS Bluetooth Classic 58 dan 80 mm | Model/firmware, cetak uji, logo, ringkas, QRIS, kombinasi, refund, tiket dapur |
| DEV-05 | Izin Bluetooth ditolak lalu diberikan; putus printer sesudah bayar | Invoice tetap satu; cetak ulang nomor asli |
| DEV-06 | Scanner mode keyboard | Kode nol depan, kode tak dikenal, kategori berbeda, bahan tidak muncul |
| DEV-07 | Mode pesawat, restart paksa pada keranjang/Open Bill, proses bayar terhenti | Draf/data pulih, tidak ada transaksi ganda |
| DEV-08 | Ruang hampir penuh pada instance uji; transaksi dan backup gagal | Data aktif tetap utuh, tidak ditandai berhasil tanpa commit |
| DEV-09 | Backup/restore semua outlet, file rusak dan sandi salah | Transaksi, stok, saldo, Open Bill, shift identik; file salah tidak mengganti data |
| DEV-10 | Upgrade asli 1.2.1 ke kandidat di instance dummy terpisah | Package/cert sama, versionCode lebih tinggi, tidak uninstall; data lama terbukti utuh |
| DEV-11 | UAT dengan klien | Hasil aktual, catatan, persetujuan pengguna |

Tidak ada perangkat fisik atau signing key produksi di cloud. Render dan unit test bukan pengganti uji perangkat.

Bukti dev baru: SQLite limit test lulus dengan write failure SQLiteFull dan transaksi rollback (Room dapat melaporkan rollback tambahan; data lama tetap utuh). Layout PDF lulus unit, namun native PdfDocument tidak didukung Robolectric, sehingga UAT-18 ekspor PDF aktual tetap perlu diuji pada Android.
