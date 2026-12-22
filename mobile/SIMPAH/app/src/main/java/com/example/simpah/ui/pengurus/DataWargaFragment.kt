package com.example.simpah.ui.pengurus

import android.os.Bundle
import android.view.View
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentListBinding
import com.example.simpah.ui.warga.BarisAdapter
import com.example.simpah.ui.warga.BarisItem
import com.example.simpah.util.formatRupiah

class DataWargaFragment : Fragment(R.layout.fragment_list) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentListBinding.bind(view)
        b.tvJudul.text = "Data Warga"
        b.tilCari.visibility = View.VISIBLE
        val adapter = BarisAdapter(emptyList())
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter

        fun tampil() {
            val kata = b.etCari.text.toString().trim().lowercase()
            val data = Repo.daftarWarga()
                .filter {
                    kata.isEmpty() ||
                        it.nama.lowercase().contains(kata) ||
                        it.alamat.lowercase().contains(kata) ||
                        it.email.lowercase().contains(kata)
                }
                .map {
                    BarisItem(it.id, it.nama, "${it.alamat} • ${it.email}", formatRupiah(Repo.saldoWarga(it.id)), "")
                }
            adapter.submit(data)
            b.tvKosong.text = if (kata.isEmpty()) "Belum ada warga terdaftar" else "Tidak ada warga yang cocok"
            b.tvKosong.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
        }

        b.etCari.doAfterTextChanged { tampil() }
        Repo.observe(viewLifecycleOwner) { tampil() }
    }
}
