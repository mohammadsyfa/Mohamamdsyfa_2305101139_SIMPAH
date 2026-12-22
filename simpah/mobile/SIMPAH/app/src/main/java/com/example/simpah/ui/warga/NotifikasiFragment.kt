package com.example.simpah.ui.warga

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentListBinding
import com.example.simpah.model.Status
import com.example.simpah.util.formatBerat
import com.example.simpah.util.formatRupiah

class NotifikasiFragment : Fragment(R.layout.fragment_list) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentListBinding.bind(view)
        b.tvJudul.text = "Notifikasi"
        val adapter = BarisAdapter(emptyList())
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter

        Repo.observe(viewLifecycleOwner) {
            val id = Repo.penggunaAktif?.id
            val daftar = mutableListOf<BarisItem>()

            Repo.jadwalAkanDatang().firstOrNull()?.let {
                daftar.add(BarisItem("n-jadwal", "Pengingat jadwal setor", "${it.tanggal} • ${it.lokasi} • ${it.keterangan}", "", ""))
            }

            Repo.setoranList.filter { it.idWarga == id && it.status != Status.MENUNGGU }.reversed().forEach {
                val judul = if (it.status == Status.SELESAI) "Setoran dikonfirmasi" else "Setoran ditolak"
                val isi = if (it.status == Status.SELESAI) {
                    "${it.jenisSampah} ${formatBerat(it.beratKg)} bernilai ${formatRupiah(it.total)} masuk ke saldo"
                } else {
                    "${it.jenisSampah} ${formatBerat(it.beratKg)} tidak dapat diterima"
                }
                daftar.add(BarisItem(it.id, judul, isi, "", ""))
            }

            Repo.penarikanList.filter { it.idWarga == id && it.status != Status.MENUNGGU }.reversed().forEach {
                val judul = if (it.status == Status.DISETUJUI) "Penarikan disetujui" else "Penarikan ditolak"
                daftar.add(BarisItem(it.id, judul, "${formatRupiah(it.jumlah)} • ${it.tanggal}", "", ""))
            }

            adapter.submit(daftar)
            b.tvKosong.text = "Belum ada notifikasi"
            b.tvKosong.visibility = if (daftar.isEmpty()) View.VISIBLE else View.GONE
        }
    }
}
