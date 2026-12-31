# Ombra POS

Aplikasi kasir lokal untuk satu tablet. Android 8.0 (API 26) atau lebih baru. Buat PIN Owner sebelum tablet diserahkan ke kasir. Tanpa akun, pengguna memiliki akses penuh. Gunakan kunci layar perangkat.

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

Gunakan JDK 21, Android SDK platform 35 dan Build Tools 35.0.0. Atur ANDROID_HOME atau sdk.dir di local.properties. Jalankan `./gradlew testQaUnitTest assembleQa lintQa` untuk menguji varian QA yang terpisah. Jalankan `./gradlew assembleRelease` lalu tandatangani APK dengan apksigner menggunakan kunci aplikasi yang sama pada setiap pembaruan. Simpan keystore dan kredensial di luar Git. Naikkan versionCode untuk versi berikutnya.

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

## Panduan operasional 1.2

**Pemasangan.** Cadangkan data ke PC dan periksa sandi sebelum memperbarui. Seret APK terbaru dari folder `releases` ke LDPlayer. Untuk pembaruan selanjutnya, buka `Update-LDPlayer.cmd` dari salinan Git lokal pada branch main. Skrip memerlukan Git, ADB, internet untuk mengambil pembaruan, dan emulator-5554 aktif. Aplikasi kasir sendiri tetap berjalan offline. Skrip tidak menghapus data bila instalasi gagal.

**Akses.** Buka Pegawai, buat Owner dan simpan PIN 6–12 angka di tempat aman. Tambahkan Supervisor atau Kasir. Tekan Kunci saat berganti orang. Owner mengelola akun dan pengaturan. Supervisor dapat mengatur stok, produk, laporan dan refund. Kasir meminta supervisor masuk untuk melakukan refund atau pembatalan. Absensi dan aktivitas tersedia di Pegawai.

**Fitur.** Buka Pengaturan, pilih Fitur, layanan dan pembayaran. Selesaikan pesanan terbuka sebelum mengubah fitur. Aktifkan Shift bila memperbarui versi lama. Pada tablet baru Shift aktif sejak awal. Buka shift, isi modal awal dan catat transfer laci di Kas masuk atau Kas keluar. Catat belanja sekali saja melalui Pengeluaran dengan sumber Kas tunai. Rekonsiliasi menggunakan waktu input shift meski tanggal pengeluaran diubah. Tutup dengan kas fisik aktual.

**Harga.** Pajak produk dan biaya layanan default 0%. Tarif berupa persen bulat. Grosir mengganti harga satuan saat jumlah mencapai batas. Diskon persen memakai nilai terbesar antara diskon kasir dan member. Potongan nominal ditambahkan ke diskon member hingga maksimal subtotal. Penukaran poin mengurangi nilai sebelum pajak dan layanan. Pajak dihitung proporsional terhadap nilai produk setelah potongan. Layanan dikenakan pada dasar yang sama. Pecahan rupiah dibulatkan ke bawah. Konfirmasi tarif dan aturan ini dengan pemilik sebelum digunakan. Laporan penjualan memakai nilai tagihan termasuk pajak dan layanan, estimasi laba mengurangi pajak.

**Produk.** Tambahkan bahan baku di Produk dengan satuan g, ml atau pcs, stok dan modal per satuan. Isi jumlah bahan per sajian pada produk jual. Produk beresep memakai stok bahan. Isi tanggal kedaluwarsa per produk atau bahan. Inventori menampilkan peringatan tujuh hari sebelumnya, tanpa notifikasi latar belakang dan tanpa nomor batch. Arahkan pemindai barcode mode keyboard ke Cari produk, lalu ketuk Tambah. CSV memakai UTF-8 dan pemisah titik koma, tanpa titik koma dalam isi. Unduh templat lewat tombol CSV di Produk atau Pelanggan. Format kolom telepon dan barcode sebagai teks agar nol awal tetap ada. Impor menambah maksimal 2.000 baris. Ekspor katalog hanya berisi data dasar, gunakan cadangan untuk pemulihan lengkap.

**Pesanan.** Antrean dimulai saat Simpan Bill atau pembayaran. Buka Pesanan untuk mengubah status, mencetak tiket dapur dan memeriksa catatan. Tiket dan struk memakai printer Bluetooth yang sama. Logo memakai perintah raster ESC/POS. Tes printer sebelum operasional.

**Pelanggan.** Pilih pelanggan terdaftar sebelum membuat kasbon. DP berupa uang tunai. Catat pelunasan di Pelanggan dengan Cash atau QRIS statis. Transaksi kasbon diakui saat penjualan. Laporan Operasional memisahkan piutang dan arus pembayaran. Refund mengembalikan dana yang telah diterima sesuai metode awal. Proses pengembalian uang secara manual. Aturan awal member memberi satu poin per Rp10.000 sebelum pajak dan layanan saat lunas. Nilai awal Rp1.000 per poin dapat diubah owner di Membership & Loyalitas. Perubahan kuantitas mereset penukaran. Kasbon tidak menerima penukaran poin. Survei setelah transaksi menggunakan skala 1–5.

## Fase 7 · Pembaruan 1.2.1

Cadangkan data sebelum memperbarui. Pasang APK dari `releases/current.txt` dengan `Update-LDPlayer.cmd` atau seret APK ke LDPlayer. Jangan menghapus aplikasi lama.

### Mendaftarkan member

1. Owner mengaktifkan Pelanggan dan Membership di Pengaturan > Fitur, layanan dan pembayaran. Atur diskon member bila ada. Tarif awal 0% tetap memberikan poin.
2. Kasir masuk ke Pelanggan > Daftar member. Isi nama dan telepon, pilih Simpan member. Nomor seluler Indonesia dengan awalan +628 dan 08 dikenali sebagai nomor yang sama. Data lama dengan nomor ganda tidak digabung otomatis.
3. Untuk pelanggan terdaftar, buka namanya dan pilih Jadikan member. Periksa identitas sebelum konfirmasi. Kasir bisa mendaftar dan menaikkan status menjadi member. Owner dan Supervisor bisa mengubah identitas serta menonaktifkan membership.
4. Pilih di kasir untuk memulai pesanan. Dari keranjang, gunakan Pilih pelanggan > Daftar pelanggan dan pilih Member. Mengetik nama tamu saja tidak menghubungkan transaksi ke akun member.
5. Status membership yang diubah berlaku pada keranjang dan Open Bill terkait. Riwayat transaksi selesai tetap sama. Poin baru masuk setelah lunas. Penukaran pada Open Bill mencadangkan poin sampai tagihan dibayar, diubah dan disimpan ulang, atau dibatalkan.

### Uji LDPlayer yang perlu dilakukan setelah pembaruan

- Gunakan akun Kasir. Buat member baru, tutup aplikasi lalu buka kembali dan cari nomor yang sama melalui filter Member. Ulangi dari keranjang. Periksa bahwa nomor yang sudah terdaftar tidak membuat akun kedua.
- Dengan diskon member 10%, transaksi Rp40.000 tanpa pajak atau layanan menjadi Rp36.000. Setelah lunas, pelanggan memperoleh tiga poin. Simpan pesanan kedua yang memakai ketiganya sebagai Open Bill. Pesanan lain tidak boleh bisa memakai poin tersebut.
- Ubah nama pelanggan melalui Supervisor. Periksa nama baru di Open Bill dan nama lama di riwayat. Nonaktifkan member dan cek bahwa potongan serta penukaran tidak tertinggal di keranjang.
- Beralih dari Riwayat terfilter ke Open Bill. Periksa pesanan dapur yang diubah setelah siap. Nomor antrean harus tetap dan status kembali ke Baru.

## Pengembangan Fase 7–8 (branch phase-7-8-continuation)

Lihat [checklist fitur dan status pengujian](FASE-7-8.md). Fitur baru saldo titipan, diskon tersimpan, dan multi-outlet lokal bisa diatur lewat Pengaturan oleh Owner. Multi-outlet memakai penyimpanan terpisah pada satu perangkat, bukan sinkronisasi antartablet. Backup mencakup semua outlet; jangan hapus aplikasi lama.

Untuk pengetesan independen, `./gradlew testQaUnitTest assembleQa` menghasilkan aplikasi **Ombra POS QA** dengan application ID `id.ombra.pos.qa`, terpisah dari `id.ombra.pos`. Instal di emulator atau perangkat uji dengan data contoh; jangan gunakan untuk transaksi sungguhan. APK QA tidak dapat menggantikan rilis produksi. Rilis produksi harus menggunakan signing key lama dan versionCode lebih tinggi setelah lolos QA.

CSV katalog lengkap memuat ID, harga, stok, kedaluwarsa, barcode, status aktif, pajak, grosir, bahan/resep dan bundel. Referensi `ID=jumlah` dipisah koma pada kolom Resep/Paket; untuk produk tanpa referensi ID boleh kosong (dibuat otomatis). Impor hanya menambah, bukan mengganti produk lama; seluruh baris divalidasi sebelum penyimpanan. Templat enam kolom lama tetap didukung. Cadangan terenkripsi tetap format pemulihan penuh (bukan CSV).

## Ombra POS QA 1.3.0

APK uji tersedia pada branch `phase-7-8-continuation` di `releases/Ombra-POS-1.3.0-qa.apk`. Seret file ke LDPlayer lalu pilih **Ombra POS QA**. Gunakan data contoh. APK ini memakai penyimpanan terpisah dari aplikasi utama. Jika Android menolak tanda tangan, jangan hapus aplikasi lama. Cadangkan data QA dan gunakan instance LDPlayer kosong. Skrip Update-LDPlayer.cmd tetap memasang versi utama.

- **Meja** menampilkan 12 meja awal per outlet. Buka Pengaturan > Kelola meja untuk mengubah daftar. Hijau berarti tersedia. Oranye berarti meja memiliki keranjang, Open Bill atau kunjungan yang masih berlangsung.
- Pilih meja sebelum atau sesudah memilih produk. Meja bersifat opsional pada Dine In. Untuk Open Bill, isi nama atau pilih meja. Pilih meja yang memiliki Open Bill untuk melanjutkan tagihan. Setelah pembayaran, Tambah pesanan membuat transaksi baru. Gunakan Pindah meja untuk memindahkan kunjungan ke meja kosong.
- Setelah tamu pergi, periksa semua tagihan, pilih **Selesai Meja** dan konfirmasi. Pembayaran, refund dan status dapur tidak menutup kunjungan. Pembatalan keranjang baru yang belum pernah disimpan atau dibayar membatalkan pilihan sementara.
- Diskon member menerima persen bulat 0–100. Hapus isi kolom sebelum mengganti angka. Sebelum menyimpan pengaturan fitur, kosongkan keranjang dan selesaikan Open Bill. Potongan manual persen dan member menggunakan tarif tertinggi. Diskon nominal dapat ditambahkan.

## Ombra POS QA 1.4.0 · Fase 9.5

Gunakan [APK QA](releases/Ombra-POS-1.4.0-qa.apk) dan [panduan uji antarmuka tablet](UJI-FASE-9.5.md). Pengaturan kini dipisah menjadi Profil dan struk, Outlet dan meja, Fitur dan diskon, Printer, serta Cadangan data. Dari Laporan pilih Operasional untuk melihat Piutang dan Saldo titipan. Gunakan data uji pada aplikasi QA.

[Lihat delapan hasil render untuk tablet](releases/Ombra-1.4.0-Pratinjau.pdf).

## Ombra POS QA 1.4.1 · Katalog tablet

[APK 1.4.1 QA](releases/Ombra-POS-1.4.1-qa.apk) memperbarui QA 1.4.0. Jalankan `releases\Install-QA.cmd` atau seret APK ke LDPlayer. Jika kategori melebihi lebar katalog, pilih **Lainnya** untuk membuka semua kategori. Kategori aktif tetap terlihat. Harga produk habis tetap sejajar dengan harga produk lain.

Uji dengan kategori tambahan panjang, pilih kategori terakhir lalu kembali ke Semua. Putar tablet dan pastikan tidak ada label yang terpotong di samping menu. Hasil uji lebar katalog tersedia di `build/tablet-preview/category-widths.png` setelah menjalankan uji render.

Ketuk ikon kalender atau area tanggal untuk memilih hari di Riwayat, Pengeluaran, Produk (kedaluwarsa), dan Laporan > Khusus. **Pilih** menerapkan tanggal. **Batal** mempertahankan nilai sebelumnya. Tekan **×** untuk menghapus filter tanggal di Riwayat atau mengosongkan kedaluwarsa produk.

Kolom rupiah menampilkan titik ribuan saat diketik. Contohnya, ketik **100000** untuk melihat **100.000**. PIN, barcode, nomor telepon, jumlah barang, dan persentase tetap seperti yang diketik.

**Barcode** cocok untuk barang kemasan. Di Produk, simpan kode unik yang tertera pada kemasan. Di Kasir, ketuk pencarian lalu gunakan pemindai mode keyboard atau ketik kode lengkap. Hasil yang cocok muncul meski kategori lain sedang aktif. Periksa nama dan harga lalu ketuk baris produk. Pencarian otomatis bersih setelah produk masuk. Ikon informasi di kolom pencarian kosong membuka petunjuk saat fitur Barcode aktif. Kamera belum didukung.

## Ombra POS QA 1.4.2 · Pesanan

Di **Pesanan → Aktif**, tekan **Selesaikan semua (jumlah)** sekali untuk memindahkan seluruh antrean aktif outlet ini ke tab **Selesai**, termasuk pesanan di luar layar. Tombol langsung bekerja tanpa konfirmasi. Status pembayaran tetap dan Open Bill masih bisa ditagih. Gunakan tombol per pesanan jika hanya sebagian yang sudah selesai.

[Unduh APK QA 1.4.2](releases/Ombra-POS-1.4.2-qa.apk) atau jalankan `releases\Install-QA.cmd` untuk memperbarui QA di LDPlayer.

## Ombra POS QA 1.4.3 · Katalog kasir

[APK QA 1.4.3](releases/Ombra-POS-1.4.3-qa.apk) menyembunyikan bahan baku dari kategori, pencarian, pemindaian barcode dan peringatan kedaluwarsa di layar Kasir. Kategori **Bahan baku** khusus untuk persediaan. Tempatkan barang yang dijual langsung di kategori penjualan. Produk dan Inventori tetap menyimpan bahan, stok, resep serta tanggal kedaluwarsa.

## Pengembangan Fase 10–11 menuju v2.0
Versi pengembangan saat ini 2.0.2 QA, versionCode 14. Lihat [roadmap](docs/ROADMAP.md), [checkpoint](docs/CHECKPOINT.md), [hasil tes](docs/TEST_REPORT.md) dan [panduan pengguna](docs/PANDUAN.md).
- Cash + QRIS, split bill, merge meja unpaid, pilihan produk dengan harga/bahan tambahan, favorit/terlaris, konversi stok, kapasitas/HPP, laporan, sesi pegawai dan onboarding owner.
- Jalankan pengujian dev dengan testQaUnitTest assembleQa lintQa. Untuk render dan integrasi tambahan gunakan -PtabletPreview testQaUnitTest; pengujian perangkat fisik dan UAT mengikuti [checklist perangkat](docs/DEVICE_CHECKLIST.md) dan [UAT](docs/UAT.md).
- APK build cloud 2.0.0 QA memakai signing debug berbeda dari APK QA 1.4.3. Jangan hapus aplikasi bila signature mismatch; gunakan instance uji lain dan backup terenkripsi. Main produksi dan signing asli tidak diubah.

### 2.0.2 QA · Pemulihan cadangan

Di layar awal atau Pengaturan → Cadangan data, pilih **Pulihkan dari file .ombra**. Periksa jumlah data setiap outlet sebelum mengonfirmasi. Jika hasil pemulihan sebelumnya kosong, periksa aplikasi dan outlet asal serta salinan lokal sebelum pemulihan. [Panduan pemeriksaan](docs/PANDUAN.md#memeriksa-cadangan-tanpa-mengubah-data).

APK ini memperbarui Ombra QA Lokal 2.0.1. Jangan menghapus aplikasi atau data lama.


Owner membuka **Pengaturan → Membership & Loyalitas** untuk mengatur belanja per poin, nilai tukar, minimal penukaran, batas persen dan penggabungan diskon member. Lihat [panduan penggunaan](docs/PANDUAN.md#mengatur-poin-member-201).

[Unduh Ombra QA Lokal](releases/Ombra-POS-2.0.2-qa-local.apk) atau jalankan `Update-QA-LDPlayer.cmd` di branch `phase-7-8-continuation`. Skrip memverifikasi SHA-256 sebelum memasang ke emulator-5554. [Detail build](releases/QA-2.0.2.txt).

Karena sertifikat [QA 2.0.0](releases/Ombra-POS-2.0.0-qa.apk) berbeda, APK ini menggunakan ID terpisah `id.ombra.pos.qa.local` dan data awal kosong. Biarkan versi lama terpasang. Gunakan data uji atau buat cadangan terenkripsi dari versi lama dan pulihkan di **Ombra QA Lokal**. Periksa saldo, transaksi, dan inventori sebelum melanjutkan pengujian. Kedua aplikasi tidak saling menyinkronkan data.

Build berdampingan menggunakan `gradle -PseparateQa assembleQa`. Build QA tanpa opsi itu tetap memakai ID lama dan memerlukan sertifikat asli untuk memperbarui instalasi sebelumnya.
