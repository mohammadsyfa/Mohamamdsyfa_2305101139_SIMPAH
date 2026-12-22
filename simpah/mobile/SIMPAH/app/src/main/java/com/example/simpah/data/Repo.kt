package com.example.simpah.data

import android.content.Context
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.simpah.model.Jadwal
import com.example.simpah.model.JenisSampah
import com.example.simpah.model.Penarikan
import com.example.simpah.model.Pengguna
import com.example.simpah.model.Peran
import com.example.simpah.model.Setoran
import com.example.simpah.model.Status
import com.example.simpah.util.Notifier
import com.example.simpah.util.formatTanggal
import com.example.simpah.util.hariIniUtc
import com.example.simpah.util.sabtuMendatang
import com.example.simpah.util.formatBerat
import com.example.simpah.util.formatRupiah
import com.example.simpah.util.tanggalSekarang
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

/**
 * Pusat data SIMPAH. Data dibaca real-time dari Cloud Firestore ke daftar (cache) di sini,
 * sehingga layar cukup membaca daftar ini dan menggambar ulang lewat observe().
 */
object Repo {

    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    var penggunaAktif: Pengguna? = null

    val penggunaList = mutableListOf<Pengguna>()
    val hargaList = mutableListOf<JenisSampah>()
    val setoranList = mutableListOf<Setoran>()
    val jadwalList = mutableListOf<Jadwal>()
    val penarikanList = mutableListOf<Penarikan>()

    /** true setelah daftar harga pertama kali dimuat dari server (bukan dari cache). */
    var hargaTermuat = false
        private set

    /** true setelah data setoran pertama kali diterima (untuk tampilan "Memuat data..."). */
    var setoranTermuat = false
        private set

    var appContext: Context? = null
    var onGalat: ((String) -> Unit)? = null

    private val statusSetoranLama = mutableMapOf<String, String>()
    private val statusPenarikanLama = mutableMapOf<String, String>()
    private var awalSetoran = true
    private var awalPenarikan = true

    private val pendengar = mutableListOf<ListenerRegistration>()
    private val pengamat = mutableListOf<() -> Unit>()

    // ---------- pengamat perubahan data ----------

    fun observe(owner: LifecycleOwner, aksi: () -> Unit) {
        pengamat.add(aksi)
        aksi()
        owner.lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                pengamat.remove(aksi)
            }
        })
    }

    private fun beritahu() {
        for (p in pengamat.toList()) p()
    }

    private fun galat(e: Exception) {
        Log.e("SIMPAH", "Firebase error", e)
        onGalat?.invoke("Gagal: ${e.message}")
    }

    // ---------- pembantu baca dokumen ----------

    private fun teks(d: DocumentSnapshot, f: String): String = d.getString(f) ?: ""
    private fun angka(d: DocumentSnapshot, f: String): Number? = d.get(f) as? Number
    private fun waktu(d: DocumentSnapshot): Long = angka(d, "createdAt")?.toLong() ?: 0L

    private fun peranDari(s: String): Peran =
        if (s.equals("PENGURUS", ignoreCase = true)) Peran.PENGURUS else Peran.WARGA

    private fun keSetoran(d: DocumentSnapshot) = Setoran(
        id = d.id,
        idWarga = teks(d, "idWarga"),
        jenisSampah = teks(d, "jenisSampah"),
        beratKg = angka(d, "beratKg")?.toDouble() ?: 0.0,
        total = angka(d, "total")?.toInt() ?: 0,
        tanggal = teks(d, "tanggal"),
        status = teks(d, "status"),
        cara = teks(d, "cara").ifEmpty { "Antar sendiri" },
        catatan = teks(d, "catatan")
    )

    private fun kePenarikan(d: DocumentSnapshot) = Penarikan(
        id = d.id,
        idWarga = teks(d, "idWarga"),
        jumlah = angka(d, "jumlah")?.toInt() ?: 0,
        tanggal = teks(d, "tanggal"),
        status = teks(d, "status")
    )

    // ---------- sinkronisasi real-time ----------

    fun mulaiSinkron() {
        berhentiSinkron()
        val user = penggunaAktif ?: return
        val pengurus = user.peran == Peran.PENGURUS

        pendengar.add(db.collection("harga").addSnapshotListener { snap, e ->
            if (e != null) { galat(e); return@addSnapshotListener }
            if (snap != null) {
                if (!snap.metadata.isFromCache) hargaTermuat = true
                hargaList.clear()
                hargaList.addAll(
                    snap.documents.sortedBy { waktu(it) }.map {
                        JenisSampah(it.id, teks(it, "nama"), angka(it, "hargaPerKg")?.toInt() ?: 0)
                    }
                )
            }
            beritahu()
        })

        pendengar.add(db.collection("jadwal").addSnapshotListener { snap, e ->
            if (e != null) { galat(e); return@addSnapshotListener }
            if (snap != null) {
                jadwalList.clear()
                jadwalList.addAll(
                    snap.documents.sortedWith(
                        compareBy<DocumentSnapshot>(
                            { val w = angka(it, "waktu")?.toLong() ?: 0L; if (w > 0L) w else Long.MAX_VALUE },
                            { waktu(it) }
                        )
                    ).map {
                        Jadwal(
                            it.id, teks(it, "tanggal"), teks(it, "lokasi"), teks(it, "keterangan"),
                            angka(it, "waktu")?.toLong() ?: 0L
                        )
                    }
                )
            }
            beritahu()
        })

        val qSetoran: Query = if (pengurus) {
            db.collection("setoran")
        } else {
            db.collection("setoran").whereEqualTo("idWarga", user.id)
        }
        pendengar.add(qSetoran.addSnapshotListener { snap, e ->
            if (e != null) { galat(e); return@addSnapshotListener }
            if (snap != null) {
                val baru = snap.documents.sortedBy { waktu(it) }.map { keSetoran(it) }
                if (!snap.metadata.isFromCache || !snap.isEmpty) setoranTermuat = true
                periksaSetoran(baru, snap.metadata.hasPendingWrites())
                setoranList.clear()
                setoranList.addAll(baru)
            }
            beritahu()
        })

        val qTarik: Query = if (pengurus) {
            db.collection("penarikan")
        } else {
            db.collection("penarikan").whereEqualTo("idWarga", user.id)
        }
        pendengar.add(qTarik.addSnapshotListener { snap, e ->
            if (e != null) { galat(e); return@addSnapshotListener }
            if (snap != null) {
                val baru = snap.documents.sortedBy { waktu(it) }.map { kePenarikan(it) }
                periksaPenarikan(baru, snap.metadata.hasPendingWrites())
                penarikanList.clear()
                penarikanList.addAll(baru)
            }
            beritahu()
        })

        if (pengurus) {
            pendengar.add(db.collection("users").addSnapshotListener { snap, e ->
                if (e != null) { galat(e); return@addSnapshotListener }
                if (snap != null) {
                    penggunaList.clear()
                    penggunaList.addAll(
                        snap.documents.sortedBy { teks(it, "nama") }.map {
                            Pengguna(it.id, teks(it, "nama"), teks(it, "email"),
                                peranDari(teks(it, "peran")), teks(it, "alamat"))
                        }
                    )
                }
                beritahu()
            })
        } else {
            penggunaList.clear()
            penggunaList.add(user)
        }
    }

    fun berhentiSinkron() {
        for (p in pendengar) p.remove()
        pendengar.clear()
        hargaList.clear()
        jadwalList.clear()
        setoranList.clear()
        penarikanList.clear()
        penggunaList.clear()
        hargaTermuat = false
        setoranTermuat = false
        statusSetoranLama.clear()
        statusPenarikanLama.clear()
        awalSetoran = true
        awalPenarikan = true
    }

    // ---------- pemberitahuan perubahan status ----------

    private fun periksaSetoran(baru: List<Setoran>, lokal: Boolean) {
        val user = penggunaAktif
        if (!awalSetoran && !lokal && user != null) {
            for (s in baru) {
                val lama = statusSetoranLama[s.id]
                if (user.peran == Peran.PENGURUS) {
                    if (lama == null && s.status == Status.MENUNGGU && s.idWarga != user.id) {
                        Notifier.tampil(
                            appContext, "Pengajuan setoran baru",
                            "${namaWarga(s.idWarga)} • ${s.jenisSampah} ${formatBerat(s.beratKg)}",
                            s.id.hashCode()
                        )
                    }
                } else if (lama == Status.MENUNGGU && s.status != Status.MENUNGGU) {
                    if (s.status == Status.SELESAI) {
                        Notifier.tampil(
                            appContext, "Setoran dikonfirmasi",
                            "${s.jenisSampah} ${formatBerat(s.beratKg)} bernilai ${formatRupiah(s.total)} masuk ke saldo",
                            s.id.hashCode()
                        )
                    } else {
                        Notifier.tampil(
                            appContext, "Setoran ditolak",
                            "${s.jenisSampah} ${formatBerat(s.beratKg)} tidak dapat diterima",
                            s.id.hashCode()
                        )
                    }
                }
            }
        }
        statusSetoranLama.clear()
        for (s in baru) statusSetoranLama[s.id] = s.status
        awalSetoran = false
    }

    private fun periksaPenarikan(baru: List<Penarikan>, lokal: Boolean) {
        val user = penggunaAktif
        if (!awalPenarikan && !lokal && user != null) {
            for (p in baru) {
                val lama = statusPenarikanLama[p.id]
                if (user.peran == Peran.PENGURUS) {
                    if (lama == null && p.status == Status.MENUNGGU && p.idWarga != user.id) {
                        Notifier.tampil(
                            appContext, "Pengajuan penarikan baru",
                            "${namaWarga(p.idWarga)} • ${formatRupiah(p.jumlah)}",
                            p.id.hashCode()
                        )
                    }
                } else if (lama == Status.MENUNGGU && p.status != Status.MENUNGGU) {
                    val judul = if (p.status == Status.DISETUJUI) "Penarikan disetujui" else "Penarikan ditolak"
                    Notifier.tampil(appContext, judul, formatRupiah(p.jumlah), p.id.hashCode())
                }
            }
        }
        statusPenarikanLama.clear()
        for (p in baru) statusPenarikanLama[p.id] = p.status
        awalPenarikan = false
    }

    // ---------- autentikasi ----------

    fun muatProfil(uid: String, selesai: (Pengguna?) -> Unit) {
        db.collection("users").document(uid).get()
            .addOnSuccessListener { d ->
                if (d.exists()) {
                    val p = Pengguna(
                        uid, teks(d, "nama"), teks(d, "email"),
                        peranDari(teks(d, "peran")), teks(d, "alamat")
                    )
                    penggunaAktif = p
                    mulaiSinkron()
                    selesai(p)
                } else {
                    selesai(null)
                }
            }
            .addOnFailureListener { galat(it); selesai(null) }
    }

    private fun pesanAuth(e: Exception): String = when (e) {
        is FirebaseAuthInvalidCredentialsException -> "Email atau kata sandi salah"
        is FirebaseAuthInvalidUserException -> "Email atau kata sandi salah"
        is FirebaseAuthUserCollisionException -> "Email sudah terdaftar"
        is FirebaseAuthWeakPasswordException -> "Kata sandi terlalu lemah"
        is FirebaseNetworkException -> "Tidak ada koneksi internet"
        else -> e.message ?: "Terjadi kesalahan"
    }

    fun masuk(email: String, sandi: String, selesai: (Pengguna?, String?) -> Unit) {
        auth.signInWithEmailAndPassword(email, sandi)
            .addOnSuccessListener { hasil ->
                val uid = hasil.user?.uid
                if (uid == null) {
                    selesai(null, "Gagal masuk")
                } else {
                    muatProfil(uid) { p ->
                        if (p == null) {
                            auth.signOut()
                            selesai(null, "Profil pengguna tidak ditemukan")
                        } else {
                            selesai(p, null)
                        }
                    }
                }
            }
            .addOnFailureListener { selesai(null, pesanAuth(it)) }
    }

    fun daftar(
        nama: String, email: String, sandi: String, alamat: String,
        selesai: (Pengguna?, String?) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, sandi)
            .addOnSuccessListener { hasil ->
                val uid = hasil.user?.uid
                if (uid == null) {
                    selesai(null, "Gagal membuat akun")
                } else {
                    val data = hashMapOf<String, Any>(
                        "nama" to nama,
                        "email" to email,
                        "peran" to Peran.WARGA.name,
                        "alamat" to alamat,
                        "createdAt" to System.currentTimeMillis()
                    )
                    db.collection("users").document(uid).set(data)
                        .addOnSuccessListener {
                            val p = Pengguna(uid, nama, email, Peran.WARGA, alamat)
                            penggunaAktif = p
                            mulaiSinkron()
                            selesai(p, null)
                        }
                        .addOnFailureListener { selesai(null, "Gagal menyimpan profil: ${it.message}") }
                }
            }
            .addOnFailureListener { selesai(null, pesanAuth(it)) }
    }

    fun resetSandi(email: String, selesai: (String) -> Unit) {
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener {
                selesai("Jika email terdaftar, tautan atur ulang kata sandi sudah dikirim")
            }
            .addOnFailureListener { selesai(pesanAuth(it)) }
    }

    fun ubahProfil(nama: String, alamat: String, selesai: (Boolean) -> Unit) {
        val user = penggunaAktif ?: return
        val data = hashMapOf<String, Any>("nama" to nama, "alamat" to alamat)
        db.collection("users").document(user.id).update(data)
            .addOnSuccessListener {
                val baru = user.copy(nama = nama, alamat = alamat)
                penggunaAktif = baru
                val i = penggunaList.indexOfFirst { it.id == user.id }
                if (i >= 0) penggunaList[i] = baru
                beritahu()
                selesai(true)
            }
            .addOnFailureListener { galat(it); selesai(false) }
    }

    fun keluar() {
        berhentiSinkron()
        penggunaAktif = null
        auth.signOut()
    }

    // ---------- tulis data ----------

    fun tambahSetoran(
        idWarga: String, jenis: String, berat: Double, total: Int, status: String,
        cara: String = "Antar sendiri", catatan: String = ""
    ) {
        val data = hashMapOf<String, Any>(
            "idWarga" to idWarga,
            "jenisSampah" to jenis,
            "beratKg" to berat,
            "total" to total,
            "tanggal" to tanggalSekarang(),
            "status" to status,
            "cara" to cara,
            "catatan" to catatan,
            "createdAt" to System.currentTimeMillis()
        )
        db.collection("setoran").add(data).addOnFailureListener { galat(it) }
    }

    fun konfirmasiSetoran(id: String, berat: Double, total: Int) {
        val data = hashMapOf<String, Any>(
            "beratKg" to berat,
            "total" to total,
            "status" to Status.SELESAI
        )
        db.collection("setoran").document(id).update(data).addOnFailureListener { galat(it) }
    }

    fun tolakSetoran(id: String) {
        val data = hashMapOf<String, Any>("status" to Status.DITOLAK)
        db.collection("setoran").document(id).update(data).addOnFailureListener { galat(it) }
    }

    fun ajukanPenarikan(idWarga: String, jumlah: Int) {
        val data = hashMapOf<String, Any>(
            "idWarga" to idWarga,
            "jumlah" to jumlah,
            "tanggal" to tanggalSekarang(),
            "status" to Status.MENUNGGU,
            "createdAt" to System.currentTimeMillis()
        )
        db.collection("penarikan").add(data).addOnFailureListener { galat(it) }
    }

    fun prosesPenarikan(id: String, statusBaru: String) {
        val data = hashMapOf<String, Any>("status" to statusBaru)
        db.collection("penarikan").document(id).update(data).addOnFailureListener { galat(it) }
    }

    fun simpanHarga(nama: String, harga: Int, idLama: String?) {
        if (idLama == null) {
            val data = hashMapOf<String, Any>(
                "nama" to nama,
                "hargaPerKg" to harga,
                "createdAt" to System.currentTimeMillis()
            )
            db.collection("harga").add(data).addOnFailureListener { galat(it) }
        } else {
            val data = hashMapOf<String, Any>("hargaPerKg" to harga)
            db.collection("harga").document(idLama).update(data).addOnFailureListener { galat(it) }
        }
    }

    fun tambahJadwal(tanggal: String, waktu: Long, lokasi: String, keterangan: String) {
        val data = hashMapOf<String, Any>(
            "tanggal" to tanggal,
            "waktu" to waktu,
            "lokasi" to lokasi,
            "keterangan" to keterangan,
            "createdAt" to System.currentTimeMillis()
        )
        db.collection("jadwal").add(data).addOnFailureListener { galat(it) }
    }

    fun hapusJadwal(id: String) {
        db.collection("jadwal").document(id).delete().addOnFailureListener { galat(it) }
    }

    fun jadwalLewat(): List<Jadwal> =
        jadwalList.filter { it.waktu > 0L && it.waktu < hariIniUtc() }

    /** Menghapus semua jadwal yang tanggalnya sudah lewat. Mengembalikan jumlah yang dihapus. */
    fun hapusJadwalLewat(): Int {
        val lewat = jadwalLewat()
        if (lewat.isEmpty()) return 0
        val batch = db.batch()
        for (j in lewat) batch.delete(db.collection("jadwal").document(j.id))
        batch.commit().addOnFailureListener { galat(it) }
        return lewat.size
    }

    /** Jadwal yang belum lewat (jadwal lama tanpa tanggal terstruktur tetap ditampilkan). */
    fun jadwalAkanDatang(): List<Jadwal> =
        jadwalList.filter { it.waktu == 0L || it.waktu >= hariIniUtc() }

    /** Mengisi harga dan jadwal contoh (dipakai sekali oleh pengurus saat data masih kosong). */
    fun isiDataContoh() {
        val batch = db.batch()
        val dasar = System.currentTimeMillis()
        val harga = listOf(
            "Botol plastik (PET)" to 3500,
            "Kardus" to 1800,
            "Kertas" to 1200,
            "Besi" to 4000
        )
        harga.forEachIndexed { i, (nama, h) ->
            val data = hashMapOf<String, Any>(
                "nama" to nama, "hargaPerKg" to h, "createdAt" to dasar + i
            )
            batch.set(db.collection("harga").document(), data)
        }
        val jadwal = listOf(sabtuMendatang(1), sabtuMendatang(2))
        jadwal.forEachIndexed { i, w ->
            val data = hashMapOf<String, Any>(
                "tanggal" to formatTanggal(w), "waktu" to w, "lokasi" to "Balai Desa",
                "keterangan" to "Jam 08.00 - 11.00", "createdAt" to dasar + i
            )
            batch.set(db.collection("jadwal").document(), data)
        }
        batch.commit().addOnFailureListener { galat(it) }
    }

    // ---------- pembantu hitung ----------

    fun daftarWarga(): List<Pengguna> = penggunaList.filter { it.peran == Peran.WARGA }

    fun namaWarga(id: String): String = penggunaList.find { it.id == id }?.nama ?: "Warga"

    fun hargaDari(namaJenis: String): Int = hargaList.find { it.nama == namaJenis }?.hargaPerKg ?: 0

    fun saldoWarga(idWarga: String): Int {
        val masuk = setoranList
            .filter { it.idWarga == idWarga && it.status == Status.SELESAI }
            .sumOf { it.total }
        val keluar = penarikanList
            .filter { it.idWarga == idWarga && it.status != Status.DITOLAK }
            .sumOf { it.jumlah }
        return masuk - keluar
    }
}
