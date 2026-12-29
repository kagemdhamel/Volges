# Volges

**Developer:** Kagemdhamel Vibecode

## Deskripsi

Volges Volume Gesture aplikasi ini berguna untuk kamu yang mengalami kerusakan pada tombol fisik volume pada Android kamu. Aplikasi ini gratis dan semoga bermanfaat.

Aplikasi ini memanggil **panel volume sistem bawaan Android** sehingga tetap ringan dan hemat baterai, tanpa mengganggu navigasi gesture kembali di bagian bawah layar.

### Fitur Utama

- **Area Swipe 30% Tepi Atas** (Kiri, Kanan, atau Kiri & Kanan) — dapat diatur 15%–35%, sementara 70% area tepi bawah tetap bebas untuk navigasi Back & Home Android.
- **Geser Status Bar ↔** — geser ke kiri untuk mengecilkan atau ke kanan untuk membesarkan volume secara langsung tanpa menghalangi tarikan panel notifikasi ke bawah.
- **Berjalan di Lock Screen** — mendukung akses panel volume di atas layar kunci saat Layanan Aksesibilitas diaktifkan.
- **Panel Volume Sistem Asli** — hemat memori dan daya karena langsung memunculkan slider volume bawaan Android.
- **Tile Quick Settings** — pintasan *Panel Volume* di panel notifikasi cepat.
- **Nonaktif Otomatis di Mode Mendatar** — mencegah salah sentuh saat bermain game atau menonton video penuh.

---

## Download

Unduh file APK terbaru pada halaman **Release GitHub** repositori ini:

- Buka tab **Releases** di repositori GitHub Anda.
- Pilih rilis terbaru **Volges**, lalu unduh file `Volges-*.apk`.
- Pasang APK di perangkat Android Anda (aktifkan izin *Install from unknown sources* jika diminta).

> Jika Anda ingin membuild otomatis di GitHub:
> 1. Jalankan workflow **Actions > Generate Temporary Keystore JKS**, unduh artifact `volges-temp-keystore`, lalu simpan `KEYSTORE_BASE64`, `STORE_PASSWORD`, dan `KEY_PASSWORD` ke **Settings > Secrets and variables > Actions** (hapus artifact run setelah disalin).
> 2. Jalankan workflow **Actions > Build Release APK** secara manual (masukkan `version_name`, misalnya `1.0.0`) atau push git tag seperti `v1.0.0`. `versionCode` otomatis dihitung dari SemVer (`MAJOR*10000 + MINOR*100 + PATCH`, contoh `1.2.3` → `10203`) dan APK ter-sign bernama `Volges-v<versionName>-<versionCode>.apk` otomatis terunggah ke **Releases**.

---

## Tutorial Penggunaan

### 1. Instal & Buka Volges
Setelah aplikasi terpasang, buka **Volges** untuk masuk ke tab **Beranda**.

### 2. Aktifkan Izin Layanan Aksesibilitas (Disarankan)
1. Pada tab **Beranda**, ketuk tombol **Aktifkan** pada kartu **Layanan Aksesibilitas**.
2. Di Pengaturan Android, pilih **Volges Volume Gesture** lalu aktifkan saklarnya.
3. Kembali ke aplikasi — indikator status akan berubah menjadi **Aktif Penuh · Lock Screen**.

*Alternatif:* Jika tidak ingin mengaktifkan Layanan Aksesibilitas, Anda dapat mengaktifkan **Mode Overlay Standar** (catatan: Android membatasi overlay standar agar tidak tampil di Lock Screen).

### 3. Cara Mengatur Volume
- **Swipe Tepi Atas (30%):** Geser dari tepi kiri atau kanan bagian atas layar ke arah dalam untuk memunculkan panel volume sistem.
- **Geser Status Bar:** Geser ke **kanan** pada baris jam/baterai paling atas untuk menaikkan volume, atau ke **kiri** untuk menurunkan volume. Tarik lurus ke **bawah** tetap membuka panel notifikasi.
- **Tile Quick Settings:** Tarik panel Quick Settings, tekan ikon edit, lalu tambahkan tombol **Panel Volume**.

### 4. Sesuaikan Gesture
Buka tab **Gesture** untuk mengatur:
- Sisi aktif (**Kiri**, **Kanan**, atau **Kiri & Kanan**).
- Tinggi area swipe (default **30%**), lebar sentuh, jarak dari atas, dan transparansi garis indikator (0% untuk tersembunyi penuh).
- Jenis aksi tepi atas (**Panel Sistem** atau **Atur Langsung**).
- Sensitivitas & target suara geser status bar (**Media**, **Dering**, atau **Otomatis**).
- Aktivasi **Lock Screen**, **Nonaktif Saat Layar Mendatar**, getar halus, dan tombol **Kembalikan Pengaturan Bawaan**.
