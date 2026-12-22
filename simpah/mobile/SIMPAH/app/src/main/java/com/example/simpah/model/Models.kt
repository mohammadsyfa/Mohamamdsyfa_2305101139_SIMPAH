package com.example.simpah.model

enum class Peran { WARGA, PENGURUS }

object Status {
    const val MENUNGGU = "Menunggu"
    const val SELESAI = "Selesai"
    const val DISETUJUI = "Disetujui"
    const val DITOLAK = "Ditolak"
}

data class Pengguna(
    val id: String,
    val nama: String,
    val email: String,
    val peran: Peran,
    val alamat: String
)

data class JenisSampah(
    val id: String,
    val nama: String,
    var hargaPerKg: Int
)

data class Setoran(
    val id: String,
    val idWarga: String,
    var jenisSampah: String,
    var beratKg: Double,
    var total: Int,
    val tanggal: String,
    var status: String,
    val cara: String = "Antar sendiri",
    val catatan: String = ""
)

data class Jadwal(
    val id: String,
    val tanggal: String,
    val lokasi: String,
    val keterangan: String,
    val waktu: Long = 0L
)

data class Penarikan(
    val id: String,
    val idWarga: String,
    val jumlah: Int,
    val tanggal: String,
    var status: String
)
