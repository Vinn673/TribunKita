# TribunKita

TribunKita adalah prototipe Android untuk simulasi pemesanan tiket pertandingan dan konser di Stadion Utama Gelora Bung Karno. Pengguna dapat menjelajahi stadion dalam 3D, memilih tribun dan kursi, lalu membuka kembali e-tiket berkode QR setelah checkout.

## Fitur

- **Stadion 3D offline** dengan rotasi, zoom, preset kamera, serta opsi untuk menampilkan atap dan warna kategori. Tribun juga dapat dipilih dari daftar yang menampilkan harga dan sisa kursi.
- **Reservasi kursi** dengan waktu checkout 10 menit. Kursi kembali tersedia saat reservasi kedaluwarsa.
- **E-tiket dan riwayat** dengan kode QR yang dibuat di perangkat. Tiket otomatis tersimpan di **Tiket Saya** setelah pembayaran simulasi dikonfirmasi.
- **Lokasi GBK** dengan perkiraan jarak garis lurus jika izin lokasi diberikan. Petunjuk arah dibuka di aplikasi peta atau browser.
- **Peta GBK** dari OpenStreetMap di halaman Lokasi. Peta dapat digeser dan diperbesar, dan menampilkan perkiraan posisi pengguna setelah lokasi dibagikan. Peta memerlukan internet.
- **Simulasi Anti Calo** di Setelan, dengan batas 2 tiket per orang, harga jual ulang maksimal harga asli, dan pencocokan nama pemilik di gerbang. Aturan ini hanya simulasi dan belum berlaku pada pemesanan asli.
- **Simulasi Penjaga Gerbang** di Setelan. Pengguna berperan sebagai penjaga: memindai QR contoh tanpa kamera, mencocokkan data blockchain dengan nama di KTP, lalu mengizinkan atau menolak pengunjung.
- **Navigasi bawah** untuk Tiket, Lokasi, Akun, dan Setelan.
- **Tema Terang dan Gelap** di Setelan, dengan Terang sebagai pilihan bawaan.
- **Verifikasi blockchain** pada e-tiket. Setiap tiket yang sudah dibayar dicatat sebagai blok berantai (SHA-256 dan proof-of-work), dan layar E-Tiket menampilkan status **Terverifikasi blockchain** atau peringatan bila data tiket dimanipulasi.

Pembayaran bersifat simulasi, dan QR berisi kode pemesanan demo. Pengguna masuk dengan akun email untuk mengakses katalog, stok kursi bersama, dan tiket per akun.

## Menjalankan proyek

Siapkan Android Studio dengan **Android SDK 37** untuk kompilasi dan perangkat atau emulator dengan **Android 7.0 (API 24)** atau lebih baru untuk menjalankan aplikasi. Gradle Wrapper sudah tersedia di repo. Sinkronisasi pertama dapat memerlukan internet untuk mengunduh dependensi dan toolchain Gradle.

```powershell
git clone https://github.com/Vinn673/TribunKita.git
cd TribunKita
```

Buka folder `TribunKita` di Android Studio, tunggu Gradle Sync selesai, lalu pilih perangkat dan klik **Run**. Nama aplikasi pada launcher saat ini adalah **BookTicket**.

Tambahkan `tribunkita.supabase.key=sb_publishable_...` ke `local.properties` di root proyek, lalu jalankan Gradle Sync. Gunakan publishable key dari proyek demo TribunKita yang sudah memiliki migrasi reservasi. Pada layar awal, pilih **Buat Akun**, masukkan alamat email dan kata sandi khusus TribunKita, lalu kembali ke **Masuk**. Jika **Confirm email** aktif di Supabase, konfirmasi alamat email dulu sebelum masuk. Untuk proyek demo yang mengizinkan masuk langsung setelah pendaftaran, nonaktifkan **Confirm email** di pengaturan provider Email.

Untuk build dan pemeriksaan dari PowerShell, jalankan perintah berikut dari folder proyek.

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat lint testDebugUnitTest
```

APK debug tersedia di `app/build/outputs/apk/debug/app-debug.apk`. Untuk menjalankan tes Android, sambungkan perangkat atau nyalakan emulator, lalu jalankan `.\gradlew.bat connectedDebugAndroidTest`. Tes mencakup penyimpanan tiket, konfirmasi ganda, urutan riwayat, dan spasi antarbaris untuk judul panjang dengan font besar.

## Teknologi

| Bagian | Implementasi |
| --- | --- |
| Antarmuka Android | Java, layout XML, ViewBinding, Material Components, dan RecyclerView |
| Penyimpanan | Room untuk acara, kursi, reservasi, dan tiket. SharedPreferences untuk tema. |
| Hitung mundur | Android bound service dengan waktu kedaluwarsa yang tersimpan |
| Stadion 3D | Three.js lokal di Android WebView |
| QR tiket | ZXing |
| Lokasi | Izin lokasi perkiraan dan Android LocationManager |
| Peta | osmdroid dengan data OpenStreetMap |
| Blockchain tiket | Ledger lokal SHA-256 dengan proof-of-work di database Room terpisah (`tribunchain.db`) |

Rancangan awal dan skenario demo ada di [documentation.txt](documentation.txt).

## Blockchain tiket (TribunChain)

TribunKita menyimpan setiap tiket yang sudah dibayar ke dalam blockchain lokal di perangkat. Tujuannya agar keaslian e-tiket dapat diperiksa dan setiap perubahan data tiket dapat terdeteksi.

- **Blok genesis** dibuat otomatis saat tiket pertama dicatat.
- **Setiap blok** berisi data tiket (kode pemesanan, acara, tribun, kursi, total, waktu terbit), hash SHA-256 blok sebelumnya, nonce, dan hash blok itu sendiri.
- **Proof-of-work** ringan: hash blok harus diawali `000`.
- **Verifikasi** dijalankan setiap kali E-Tiket dibuka. Seluruh rantai dihitung ulang dan isi blok dicocokkan dengan data tiket saat ini.

Status yang tampil di layar E-Tiket:

| Status | Arti |
| --- | --- |
| ⛓ Terverifikasi blockchain · Blok #N | Rantai utuh dan data tiket cocok dengan bloknya |
| ⚠ Data tiket tidak cocok dengan blockchain | Data tiket atau rantai telah diubah |
| Tiket ini belum tercatat di blockchain | Tiket belum disegel ke dalam blok |

Ledger disimpan di `tribunchain.db`, terpisah dari database pemesanan, dan kodenya ada di [`data/chain`](app/src/main/java/com/example/bookticket/data/chain). Ini adalah blockchain lokal per perangkat, bukan jaringan publik, sehingga tidak memerlukan wallet atau biaya transaksi. Uji unitnya ada di `TicketChainTest` dan ikut berjalan dengan `.\gradlew.bat testDebugUnitTest`.

## Kredit

Geometri stadion dan aturan zona diadaptasi dari [GBK Arena Experience](https://github.com/ezramathias14-web/gbk-arena-experience/tree/1335460). Viewer memakai Three.js yang dibundel bersama [lisensinya](app/src/main/assets/three-LICENSE.txt).
