# TribunKita

TribunKita adalah prototipe Android untuk simulasi pemesanan tiket pertandingan dan konser di Stadion Utama Gelora Bung Karno. Pengguna dapat menjelajahi stadion dalam 3D, memilih tribun dan kursi, lalu membuka kembali e-tiket berkode QR setelah checkout.

## Fitur

- **Stadion 3D offline** dengan rotasi, zoom, preset kamera, serta opsi untuk menampilkan atap dan warna kategori. Tribun juga dapat dipilih dari daftar yang menampilkan harga dan sisa kursi.
- **Reservasi kursi** dengan waktu checkout 10 menit. Kursi kembali tersedia saat reservasi kedaluwarsa.
- **E-tiket dan riwayat** dengan kode QR yang dibuat di perangkat. Tiket otomatis tersimpan di **Tiket Saya** setelah pembayaran simulasi dikonfirmasi.
- **Lokasi GBK** dengan perkiraan jarak garis lurus jika izin lokasi diberikan. Petunjuk arah dibuka di aplikasi peta atau browser.
- **Tema Terang, Gelap, dan Ikuti Sistem** dengan preferensi yang tersimpan di perangkat.

Data acara dan inventaris kursi adalah data demo yang tersimpan per perangkat. Pembayaran bersifat simulasi, dan QR berisi kode pemesanan demo.

## Menjalankan proyek

Siapkan Android Studio dengan **Android SDK 37** untuk kompilasi dan perangkat atau emulator dengan **Android 7.0 (API 24)** atau lebih baru untuk menjalankan aplikasi. Gradle Wrapper sudah tersedia di repo. Sinkronisasi pertama dapat memerlukan internet untuk mengunduh dependensi dan toolchain Gradle.

```powershell
git clone https://github.com/Vinn673/TribunKita.git
cd TribunKita
```

Buka folder `TribunKita` di Android Studio, tunggu Gradle Sync selesai, lalu pilih perangkat dan klik **Run**. Nama aplikasi pada launcher saat ini adalah **BookTicket**.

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

Rancangan awal dan skenario demo ada di [documentation.txt](documentation.txt).

## Kredit

Geometri stadion dan aturan zona diadaptasi dari [GBK Arena Experience](https://github.com/ezramathias14-web/gbk-arena-experience/tree/1335460). Viewer memakai Three.js yang dibundel bersama [lisensinya](app/src/main/assets/three-LICENSE.txt).
