package com.example.simpah.ui.pengurus

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentBerandaPengurusBinding
import com.example.simpah.model.Status
import com.example.simpah.util.formatBerat
import com.example.simpah.util.formatRupiah
import com.example.simpah.util.toast

class BerandaPengurusFragment : Fragment(R.layout.fragment_beranda_pengurus) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentBerandaPengurusBinding.bind(view)
        val nav = findNavController()

        b.btnInput.setOnClickListener { nav.navigate(R.id.action_bp_to_input) }
        b.btnPenarikan.setOnClickListener { nav.navigate(R.id.action_bp_to_penarikan) }
        b.btnHarga.setOnClickListener { nav.navigate(R.id.action_bp_to_harga) }
        b.btnJadwal.setOnClickListener { nav.navigate(R.id.action_bp_to_jadwal) }
        b.btnRekap.setOnClickListener { nav.navigate(R.id.action_bp_to_rekap) }
        b.btnSeed.setOnClickListener {
            b.btnSeed.isEnabled = false
            Repo.isiDataContoh()
            requireContext().toast("Data contoh ditambahkan")
        }

        Repo.observe(viewLifecycleOwner) {
            b.tvSapaan.text = "Halo, ${Repo.penggunaAktif?.nama ?: "Pengurus"}"

            val selesai = Repo.setoranList.filter { it.status == Status.SELESAI }
            b.tvStatPengajuan.text =
                Repo.setoranList.count { it.status == Status.MENUNGGU }.toString()
            b.tvStatPenarikan.text =
                Repo.penarikanList.count { it.status == Status.MENUNGGU }.toString()
            b.tvStatKg.text = formatBerat(selesai.sumOf { it.beratKg })
            b.tvStatNilai.text = formatRupiah(selesai.sumOf { it.total })

            b.btnSeed.visibility =
                if (Repo.hargaTermuat && Repo.hargaList.isEmpty()) View.VISIBLE else View.GONE
        }
    }
}
