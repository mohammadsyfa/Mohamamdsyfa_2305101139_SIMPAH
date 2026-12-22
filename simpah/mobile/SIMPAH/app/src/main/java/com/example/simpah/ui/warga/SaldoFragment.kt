package com.example.simpah.ui.warga

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentSaldoBinding
import com.example.simpah.util.formatRupiah
import com.example.simpah.util.toast

class SaldoFragment : Fragment(R.layout.fragment_saldo) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentSaldoBinding.bind(view)
        val user = Repo.penggunaAktif ?: return

        val adapter = BarisAdapter(emptyList())
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter

        Repo.observe(viewLifecycleOwner) {
            b.tvSaldo.text = formatRupiah(Repo.saldoWarga(user.id))
            val data = Repo.penarikanList
                .filter { it.idWarga == user.id }.reversed().map { it.keBaris(false) }
            adapter.submit(data)
            b.tvKosong.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
        }

        b.btnTarik.setOnClickListener {
            val jumlah = b.etJumlah.text.toString().toIntOrNull()
            if (jumlah == null || jumlah <= 0) {
                b.etJumlah.error = "Isi jumlah dengan benar"
            } else if (jumlah > Repo.saldoWarga(user.id)) {
                b.etJumlah.error = "Saldo tidak cukup"
            } else {
                Repo.ajukanPenarikan(user.id, jumlah)
                b.etJumlah.text?.clear()
                requireContext().toast("Pengajuan penarikan terkirim")
            }
        }
    }
}
