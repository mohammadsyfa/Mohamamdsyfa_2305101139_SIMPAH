package com.example.simpah.ui.warga

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentBerandaWargaBinding
import com.example.simpah.model.Status
import com.example.simpah.util.formatRupiah

class BerandaWargaFragment : Fragment(R.layout.fragment_beranda_warga) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentBerandaWargaBinding.bind(view)

        b.btnSetor.setOnClickListener {
            findNavController().navigate(R.id.action_beranda_to_form)
        }
        b.btnNotif.setOnClickListener {
            findNavController().navigate(R.id.action_beranda_to_notif)
        }
        b.cardSaldo.setOnClickListener {
            findNavController().navigate(R.id.action_beranda_to_saldo)
        }

        Repo.observe(viewLifecycleOwner) { render(b) }
    }

    private fun render(b: FragmentBerandaWargaBinding) {
        val user = Repo.penggunaAktif

        b.tvSapaan.text = "Halo, ${user?.nama ?: "Warga"}"
        b.tvSaldo.text = formatRupiah(if (user != null) Repo.saldoWarga(user.id) else 0)

        val menunggu = Repo.setoranList.count {
            it.idWarga == user?.id && it.status == Status.MENUNGGU
        }
        b.tvInfo.text = if (menunggu > 0) {
            "$menunggu setoran menunggu konfirmasi pengurus"
        } else {
            "Tidak ada setoran yang menunggu"
        }

        val jadwal = Repo.jadwalAkanDatang().firstOrNull()
        b.tvJadwal.text = if (jadwal != null) {
            "${jadwal.tanggal}\n${jadwal.lokasi}\n${jadwal.keterangan}"
        } else {
            "Belum ada jadwal"
        }

        b.tvHarga.text = if (Repo.hargaList.isEmpty()) {
            "Belum ada data harga"
        } else {
            Repo.hargaList.joinToString("\n") {
                "${it.nama}: ${formatRupiah(it.hargaPerKg)}"
            }
        }
    }
}
