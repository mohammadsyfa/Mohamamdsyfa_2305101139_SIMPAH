# SIMPAH - Sistem Informasi Bank Sampah Digital

## Identitas Mahasiswa

- Nama: Mohammad Syfa Eka Cahyo
- NIM: 2305101139
- Kelas: 7B
- Program Studi: [ISI PROGRAM STUDI]
- Mata Kuliah: Pemrograman Mobile
- Tahun Akademik: [ISI, mis. 2026/2027 Ganjil]

## Deskripsi Proyek

**SIMPAH** adalah aplikasi Android untuk mendigitalkan pengelolaan **bank sampah** di tingkat desa atau kelurahan.
Warga menabung sampah anorganik (plastik, kardus, kertas, besi) yang ditimbang dan dihitung nilainya menjadi saldo tabungan. Pengurus memverifikasi setoran dan mengelola harga serta jadwal.

### Latar Belakang dan Permasalahan
Di lingkungan penulis, bank sampah dikelola sukarela oleh pengurus warga. Setoran dicatat di buku tulis, jadwal disebar lewat obrolan, dan rekap saldo dilakukan manual setiap akhir bulan. Akibatnya data rawan salah catat dan hilang, warga tidak tahu jadwal dan harga terbaru, serta tidak bisa memantau saldo kapan saja.

### Tujuan Pengembangan
- Memudahkan warga mengetahui jadwal dan mengajukan setoran atau penjemputan sampah.
- Mengurangi kesalahan pencatatan dengan perhitungan nilai dan saldo otomatis.
- Memberi transparansi saldo dan riwayat setoran kepada setiap warga.
- Membantu pengurus membuat rekap tanpa pekerjaan manual.

## Fitur Aplikasi

**Umum**
1. Splash screen, login, dan pendaftaran akun (Firebase Authentication).
2. Lupa kata sandi (tautan atur ulang lewat email) dan ubah profil.
3. Dua peran pengguna: **Warga** dan **Pengurus**, dengan tampilan dan menu berbeda.

**Warga**
4. Beranda: saldo tabungan, jadwal terdekat, dan daftar harga sampah.
5. Setor sampah: pilih jenis, isi berat, perkiraan nilai otomatis, pilih antar sendiri atau dijemput, catatan.
6. Riwayat setoran dan penarikan beserta detail dan status (Menunggu, Selesai, Ditolak, Disetujui).
7. Saldo dan pengajuan penarikan saldo.
8. Jadwal setor (hanya jadwal yang belum lewat) dan notifikasi status.

**Pengurus**
9. Beranda: ringkasan pengajuan, penarikan, total sampah, dan total nilai.
10. Verifikasi pengajuan setoran: timbang, isi berat sebenarnya, konfirmasi atau tolak (saldo warga bertambah otomatis).
11. Input setoran langsung untuk warga.
12. Persetujuan penarikan saldo.
13. Kelola harga sampah (tambah dan ubah).
14. Kelola jadwal dengan **pemilih tanggal (date picker)**, hapus jadwal, dan penanda jadwal yang sudah lewat.
15. Data warga dengan pencarian, serta rekap bulanan (total, per bulan, per jenis sampah).

Data tersinkron **real-time** antar perangkat melalui Cloud Firestore.

## Teknologi yang Digunakan

### Mobile
- Bahasa Pemrograman: Kotlin
- Framework: Android SDK (UI berbasis XML Views, ViewBinding, Navigation Component, Material Design 3)
- Tools: Android Studio, Gradle (Kotlin DSL), Android Gradle Plugin 9.4.1

### Backend
- Backend sebagai layanan (BaaS): **Firebase** (tanpa server sendiri)
- Layanan: Firebase Authentication (Email/Password) dan Cloud Firestore
- API: Firebase Android SDK (tanpa REST API terpisah)

### Database
- DBMS: **Cloud Firestore** (database dokumen NoSQL di cloud)
- Struktur data: lihat [`database/struktur-database.md`](database/struktur-database.md)

## Arsitektur Aplikasi

```
Aplikasi Android (Kotlin, XML)
        |  Firebase Android SDK (HTTPS)
        v
Firebase Authentication  --  login / daftar / sesi
Cloud Firestore          --  users, harga, jadwal, setoran, penarikan
        ^
        |  aturan keamanan: database/firestore.rules
```

- Layar (Fragment) membaca data dari satu pusat data, `Repo.kt`, yang menyimpan cache dan mendengarkan perubahan Firestore secara real-time.
- Semua perubahan (setoran, verifikasi, harga, jadwal, penarikan) ditulis ke Firestore dan langsung muncul di perangkat lain.
- Hak akses diatur oleh aturan keamanan Firestore berdasarkan peran pengguna.

## Struktur Repository

```
simpah/
├── mobile/SIMPAH/          Source code proyek Android Studio
│   └── app/src/main/
│       ├── java/com/example/simpah/
│       │   ├── data/       Repo.kt (akses Firebase dan cache data)
│       │   ├── model/      Model data (Pengguna, Setoran, Jadwal, dll.)
│       │   ├── ui/auth/    Splash, Login, Daftar
│       │   ├── ui/warga/   Layar warga
│       │   ├── ui/pengurus/ Layar pengurus
│       │   └── util/       Format rupiah, tanggal, notifikasi
│       └── res/            Layout XML, menu, navigasi, ikon
├── database/
│   ├── struktur-database.md   Dokumentasi koleksi dan field Firestore
│   ├── firestore.rules        Aturan keamanan Firestore
│   └── screenshots/           Screenshot console Firebase
├── screenshots/            Screenshot hasil implementasi aplikasi
├── apk/                    File APK (jika tersedia)
└── README.md
```

## Persyaratan Menjalankan Aplikasi

- Android Studio versi terbaru (mendukung Android Gradle Plugin 9.4.x), JDK bawaan Android Studio.
- Android SDK API 37 (compileSdk 37), minimum Android 8.0 (API 26).
- Emulator atau HP Android dengan **koneksi internet**.
- Koneksi internet saat sync Gradle pertama kali.

## Cara Menjalankan Aplikasi

1. Clone repository ini.
2. Buka folder `mobile/SIMPAH` di Android Studio dan tunggu **Gradle Sync** selesai.
3. Pastikan file `app/google-services.json` ada (lihat bagian konfigurasi di bawah).
4. Pilih emulator atau HP, lalu klik **Run**.

Atau pasang langsung APK dari bagian **File APK** (izinkan instal dari sumber tidak dikenal).

## Konfigurasi Database (Firebase)

Aplikasi memakai Firestore, **tidak ada file SQL** dan tidak perlu import. Ada dua cara:

**A. Memakai proyek Firebase yang sudah dikonfigurasi (paling mudah)**
File `app/google-services.json` pada repository terhubung ke proyek Firebase milik penulis. Keamanan data dijaga oleh Firebase Authentication dan aturan Firestore (`database/firestore.rules`).

**B. Memakai proyek Firebase sendiri**
1. Buat proyek di [console.firebase.google.com](https://console.firebase.google.com).
2. Tambahkan aplikasi Android dengan package `com.example.simpah`, unduh `google-services.json`, dan letakkan di folder `mobile/SIMPAH/app/` (timpa yang lama).
3. Aktifkan **Authentication > Email/Password**.
4. Buat database **Firestore** (mode Production), lalu tempel isi `database/firestore.rules` di tab **Rules** dan klik **Publish**.
5. Daftar akun di aplikasi, lalu ubah field `peran` akun itu menjadi `PENGURUS` di Firestore (koleksi `users`), keluar dan masuk lagi.
6. Di Beranda pengurus, tekan **Isi data contoh** untuk mengisi harga dan jadwal awal.

## Akun Uji

| Peran | Email | Kata sandi |
|---|---|---|
| Warga | [ISI] | [ISI] |
| Pengurus | [DIKIRIM LEWAT PESAN PENGUMPULAN] | [DIKIRIM LEWAT PESAN PENGUMPULAN] |

## Screenshot Hasil Implementasi

- Aplikasi: folder [`screenshots/`](screenshots/)
- Database (console Firebase): folder [`database/screenshots/`](database/screenshots/)

## File APK

[ISI: lokasi `apk/SIMPAH.apk` atau tautan Google Drive / GitHub Releases]

## Referensi

- Undang-Undang Nomor 18 Tahun 2008 tentang Pengelolaan Sampah.
- Peraturan Menteri LHK Nomor 14 Tahun 2021 tentang Pengelolaan Sampah pada Bank Sampah.
- Android Developers: https://developer.android.com
- Firebase Documentation: https://firebase.google.com/docs
