# Ombra POS

Aplikasi kasir lokal untuk satu tablet. Android 8.0 (API 26) atau lebih baru. Seluruh pemegang tablet dapat melihat laporan dan melakukan refund. Gunakan kunci layar perangkat.

## Mulai berjualan

1. Di **Pengaturan**, isi nama, alamat, dan penutup struk. Pasangkan printer ESC/POS Bluetooth Classic lewat pengaturan Android, izinkan perangkat sekitar, pilih printer dan lebar 58 atau 80 mm. Jalankan **Cetak uji**.
2. Di **Produk**, tambahkan produk satuan beserta harga dan kategori. Lengkapi modal untuk estimasi laba. Aktifkan stok untuk barang yang dihitung. Untuk paket, pilih produk satuan beserta jumlah dan harga paket.
3. Di **Kasir**, ketuk baris produk, periksa jumlah dan pilih jenis pesanan. **Simpan Bill** memerlukan nama dan mencadangkan stok. Gunakan nomor bill untuk membedakan nama yang sama. Buka kembali lewat **Open Bill**.
4. Pilih **Bayar** lalu Cash atau QRIS. Untuk QRIS statis, periksa dana masuk di aplikasi merchant sebelum mengetuk **Transaksi Selesai**. Bila printer gagal, cetak ulang dari **Riwayat**.
5. Untuk refund penuh, buka transaksi di Riwayat. Kembalikan dana kepada pelanggan secara terpisah dan pilih hanya barang yang bisa dijual kembali. Catat alasan koreksi.
6. Di **Pengeluaran**, tandai pembelian persediaan agar modal tidak dibebankan dua kali. Di **Laporan**, cocokkan Cash dan QRIS dengan penerimaan lalu simpan atau bagikan Excel dan PDF.

## Melindungi dan memulihkan data

Di Pengaturan masukkan frasa sandi minimal delapan karakter. Simpan sandi dengan aman di luar tablet. Pilih **Simpan cadangan** dan salin file .ombra ke lokasi terpisah. Untuk penjadwalan, masukkan sandi dan pilih folder cadangan harian. Android menentukan waktu eksekusi. Cek waktu sukses dan ketersediaan ruang secara berkala.

Sebelum mengganti tablet atau menghapus aplikasi, simpan cadangan terbaru dan uji di perangkat kedua. Pilih **Pulihkan dari file**, masukkan sandi melalui kolom cadangan, pilih file, periksa tanggal dan nama usaha lalu konfirmasi penggantian seluruh data. Pilih kembali perangkat printer dan folder harian di tablet baru.

## Build

Gunakan JDK 21, Android SDK platform 35 dan Build Tools 35.0.0. Atur ANDROID_HOME atau sdk.dir di local.properties. Jalankan `./gradlew testDebugUnitTest assembleDebug` untuk pengembangan. Jalankan `./gradlew assembleRelease` lalu tandatangani APK dengan apksigner menggunakan kunci aplikasi yang sama pada setiap pembaruan. Simpan keystore dan kredensial di luar Git. Naikkan versionCode untuk versi berikutnya.

Skenario penerimaan tersedia di [PRD.md](PRD.md). Font Plus Jakarta Sans disertakan dengan lisensi [SIL OFL](OFL.txt).

## VS Code di Windows

1. Instal JDK 21 dan Android SDK dengan Platform 35, Build Tools 35.0.0, Platform Tools, Android Emulator, dan system image API 35. Buat satu perangkat virtual Pixel Tablet melalui Device Manager di Android Studio.
2. Atur variabel pengguna Windows `JAVA_HOME` ke folder JDK dan `ANDROID_HOME` ke folder SDK (biasanya `%LOCALAPPDATA%\Android\Sdk`). Tambahkan `%JAVA_HOME%\bin` dan `%ANDROID_HOME%\platform-tools` ke Path. Buka ulang VS Code.
3. Buka folder POS yang berisi gradlew.bat. Instal rekomendasi ekstensi jika perlu. Jalankan satu emulator khusus pengujian. Pastikan `adb devices` menampilkan satu perangkat berstatus `device`.
4. Tekan **Ctrl+Shift+B**. Tugas menjalankan Gradle Wrapper, memasang APK debug dan membuka Kasir. Build pertama membutuhkan internet.

Gunakan emulator kosong untuk debug. APK rilis dan debug menggunakan ID aplikasi yang sama dengan kunci berbeda. Jika muncul INSTALL_FAILED_UPDATE_INCOMPATIBLE, gunakan emulator baru agar data aplikasi lama tetap aman.

## Pembaruan 1.1 di LDPlayer

Simpan cadangan aplikasi lewat Pengaturan dan salin file ke PC. Pastikan sandi tersimpan. Pasang APK 1.1 di atas rilis 1.0 dengan menyeret APK ke emulator atau menjalankan `adb -s emulator-5554 install -r .\Ombra-POS-1.1.apk` dari folder unduhan. Jika Android menolak tanda tangan, hentikan pemasangan dan periksa varian APK. Menghapus aplikasi akan menghapus data lokal.

Setelah pembaruan, cocokkan jumlah Open Bill, produk dan transaksi dengan versi 1.0. Di Laporan, pilih periode lalu periksa Penjualan bersih, Cash dan QRIS. Refund masuk pada tanggal dana dikembalikan. Open Bill menampilkan tagihan yang masih terbuka saat ini, terpisah dari penjualan periode. Pilih tab Transaksi untuk melihat seluruh baris atau Ekspor untuk menyimpan dan membagikan laporan lengkap.
