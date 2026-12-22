# Dokumentasi Database SIMPAH

Database yang digunakan adalah **Cloud Firestore** (database dokumen NoSQL milik Firebase), sehingga tidak ada file `.sql`.
Struktur data didokumentasikan di sini sebagai pengganti skema SQL. Login dikelola oleh **Firebase Authentication** (Email/Password).

## Diagram Relasi

```mermaid
erDiagram
    USERS ||--o{ SETORAN : "idWarga"
    USERS ||--o{ PENARIKAN : "idWarga"
    HARGA ||--o{ SETORAN : "jenisSampah (nama)"
    USERS {
        string uid PK "sama dengan UID Firebase Auth"
        string nama
        string email
        string peran "WARGA atau PENGURUS"
        string alamat
        number createdAt
    }
    HARGA {
        string id PK
        string nama
        number hargaPerKg
        number createdAt
    }
    JADWAL {
        string id PK
        string tanggal "teks tampilan"
        number waktu "milidetik UTC, untuk pengurutan dan penyaringan"
        string lokasi
        string keterangan
        number createdAt
    }
    SETORAN {
        string id PK
        string idWarga FK
        string jenisSampah
        number beratKg
        number total
        string tanggal
        string status "Menunggu, Selesai, Ditolak"
        string cara "Antar sendiri atau Dijemput"
        string catatan
        number createdAt
    }
    PENARIKAN {
        string id PK
        string idWarga FK
        number jumlah
        string tanggal
        string status "Menunggu, Disetujui, Ditolak"
        number createdAt
    }
```

## Koleksi dan Field

| Koleksi | ID dokumen | Fungsi |
|---|---|---|
| `users` | UID akun Firebase | Profil dan peran pengguna |
| `harga` | otomatis | Jenis sampah dan harga per kg |
| `jadwal` | otomatis | Jadwal penyetoran di bank sampah |
| `setoran` | otomatis | Pengajuan dan catatan setoran sampah |
| `penarikan` | otomatis | Pengajuan penarikan saldo |

Saldo **tidak disimpan** sebagai field. Saldo dihitung dari:
`jumlah nilai setoran berstatus Selesai` dikurangi `jumlah penarikan yang tidak Ditolak`.

## Contoh Dokumen

```json
// users/{uid}
{ "nama": "Budi Santoso", "email": "budi@simpah.id", "peran": "WARGA", "alamat": "RT 02 RW 01", "createdAt": 1766000000000 }

// harga/{id}
{ "nama": "Botol plastik (PET)", "hargaPerKg": 3500, "createdAt": 1766000000000 }

// jadwal/{id}
{ "tanggal": "Sabtu, 27 Des 2026", "waktu": 1798329600000, "lokasi": "Balai Desa", "keterangan": "Jam 08.00 - 11.00", "createdAt": 1766000000000 }

// setoran/{id}
{ "idWarga": "<uid warga>", "jenisSampah": "Kardus", "beratKg": 4.0, "total": 7200, "tanggal": "19 Okt 2026",
  "status": "Selesai", "cara": "Antar sendiri", "catatan": "", "createdAt": 1766000000000 }

// penarikan/{id}
{ "idWarga": "<uid warga>", "jumlah": 10000, "tanggal": "20 Des 2026", "status": "Menunggu", "createdAt": 1766000000000 }
```

## Aturan Keamanan

Lihat file `firestore.rules` (ditempel di Firebase console, tab **Rules**). Ringkasnya:
- Pengguna wajib login untuk mengakses data.
- Warga hanya dapat membaca dan membuat **setoran dan penarikan miliknya sendiri**, dengan status awal `Menunggu`.
- Hanya **pengurus** yang dapat mengubah status setoran dan penarikan, serta mengelola harga dan jadwal.
- Pendaftaran dari aplikasi selalu berperan `WARGA` dan peran tidak dapat diubah oleh pengguna.

## Mengisi Data Awal (pengganti "import database")

Firestore tidak memakai file SQL untuk import. Data awal diisi dengan cara:
1. Daftar akun di aplikasi, lalu ubah field `peran` akun itu menjadi `PENGURUS` di console (Firestore > Data > users).
2. Keluar dan masuk lagi ke aplikasi. Di Beranda pengurus tekan tombol **Isi data contoh** (mengisi 4 jenis sampah dan 2 jadwal).
