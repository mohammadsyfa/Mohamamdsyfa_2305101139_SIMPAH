package com.example.simpah.ui.warga

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import android.text.InputType
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentListBinding
import com.example.simpah.databinding.FragmentProfilBinding
import com.example.simpah.model.Peran
import com.example.simpah.model.Status
import com.example.simpah.util.formatBerat
import com.example.simpah.util.buatFormDialogView
import com.example.simpah.util.buatInput
import com.example.simpah.util.formatRupiah
import com.example.simpah.util.toast

class JadwalFragment : Fragment(R.layout.fragment_list) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentListBinding.bind(view)
        b.tvJudul.text = "Jadwal Setor"
        val adapter = JadwalAdapter(emptyList())
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter
        Repo.observe(viewLifecycleOwner) {
            val data = Repo.jadwalAkanDatang()
            adapter.submit(data)
            b.tvKosong.text = "Belum ada jadwal mendatang"
            b.tvKosong.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
        }
    }
}

class RiwayatFragment : Fragment(R.layout.fragment_list) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentListBinding.bind(view)
        b.tvJudul.text = "Riwayat"
        val adapter = BarisAdapter(emptyList()) { item -> tampilkanDetail(item.id) }
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter

        Repo.observe(viewLifecycleOwner) {
            val id = Repo.penggunaAktif?.id
            val setoran = Repo.setoranList
                .filter { it.idWarga == id }.reversed().map { it.keBaris(false) }
            val penarikan = Repo.penarikanList
                .filter { it.idWarga == id }.reversed().map { it.keBaris(false) }
            val semua = setoran + penarikan
            adapter.submit(semua)
            b.tvKosong.text = if (!Repo.setoranTermuat) "Memuat data..." else "Belum ada setoran"
            b.tvKosong.visibility = if (semua.isEmpty()) View.VISIBLE else View.GONE
        }
    }
}

private fun Fragment.tampilkanDetail(id: String) {
    val s = Repo.setoranList.find { it.id == id }
    val p = Repo.penarikanList.find { it.id == id }
    val pesan = when {
        s != null -> "Jenis: ${s.jenisSampah}\nBerat: ${formatBerat(s.beratKg)}\n" +
            "Harga: ${formatRupiah(Repo.hargaDari(s.jenisSampah))}/kg\n" +
            "Nilai: ${formatRupiah(s.total)}\nTanggal: ${s.tanggal}\nCara: ${s.cara}\n" +
            "Status: ${s.status}" +
            (if (s.catatan.isNotBlank()) "\nCatatan: ${s.catatan}" else "") +
            (if (s.status == Status.MENUNGGU) "\n\n(Nilai masih perkiraan sampai ditimbang pengurus)" else "")
        p != null -> "Jumlah: ${formatRupiah(p.jumlah)}\nTanggal: ${p.tanggal}\nStatus: ${p.status}"
        else -> "Data tidak ditemukan"
    }
    AlertDialog.Builder(requireContext())
        .setTitle(if (s != null) "Detail Setoran" else "Detail Penarikan")
        .setMessage(pesan)
        .setPositiveButton("Tutup", null)
        .show()
}

class ProfilFragment : Fragment(R.layout.fragment_profil) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentProfilBinding.bind(view)

        Repo.observe(viewLifecycleOwner) {
            val user = Repo.penggunaAktif
            b.tvNama.text = user?.nama ?: "-"
            b.tvPeran.text = if (user?.peran == Peran.PENGURUS) "Pengurus" else "Warga"
            b.tvEmail.text = user?.email ?: "-"
            b.tvAlamat.text = user?.alamat ?: "-"
        }

        b.btnUbah.setOnClickListener {
            val user = Repo.penggunaAktif ?: return@setOnClickListener
            val ctx = requireContext()
            val etNama = buatInput(ctx, "Nama lengkap", InputType.TYPE_CLASS_TEXT, user.nama)
            val etAlamat = buatInput(ctx, "Alamat (RT/RW)", InputType.TYPE_CLASS_TEXT, user.alamat)
            AlertDialog.Builder(ctx)
                .setTitle("Ubah profil")
                .setView(buatFormDialogView(ctx, etNama, etAlamat))
                .setPositiveButton("Simpan") { _, _ ->
                    val nama = etNama.text.toString().trim()
                    val alamat = etAlamat.text.toString().trim()
                    if (nama.isEmpty() || alamat.isEmpty()) {
                        ctx.toast("Nama dan alamat wajib diisi")
                    } else {
                        Repo.ubahProfil(nama, alamat) { ok ->
                            if (ok) ctx.toast("Profil diperbarui")
                        }
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        b.btnKeluar.setOnClickListener {
            Repo.keluar()
            findNavController().navigate(R.id.action_global_login)
        }
    }
}
