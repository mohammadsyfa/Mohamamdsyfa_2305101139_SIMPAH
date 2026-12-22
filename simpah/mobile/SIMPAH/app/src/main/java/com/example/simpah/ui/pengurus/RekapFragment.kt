package com.example.simpah.ui.pengurus

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentListBinding
import com.example.simpah.model.Status
import com.example.simpah.ui.warga.BarisAdapter
import com.example.simpah.ui.warga.BarisItem
import com.example.simpah.util.formatBerat
import com.example.simpah.util.formatRupiah

class RekapFragment : Fragment(R.layout.fragment_list) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentListBinding.bind(view)
        b.tvJudul.text = "Rekap Bulanan"
        val adapter = BarisAdapter(emptyList())
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter

        Repo.observe(viewLifecycleOwner) {
            val selesai = Repo.setoranList.filter { it.status == Status.SELESAI }
            val daftar = mutableListOf<BarisItem>()

            daftar.add(
                BarisItem(
                    "total", "TOTAL KESELURUHAN",
                    "${selesai.size} setoran • ${formatBerat(selesai.sumOf { it.beratKg })}",
                    formatRupiah(selesai.sumOf { it.total }), ""
                )
            )

            selesai.groupBy { it.tanggal.substringAfter(" ") }.forEach { (bulan, list) ->
                daftar.add(
                    BarisItem(
                        "bulan-$bulan", "Bulan $bulan",
                        "${list.size} setoran • ${formatBerat(list.sumOf { it.beratKg })}",
                        formatRupiah(list.sumOf { it.total }), ""
                    )
                )
            }

            selesai.groupBy { it.jenisSampah }.forEach { (jenis, list) ->
                daftar.add(
                    BarisItem(
                        "jenis-$jenis", jenis,
                        formatBerat(list.sumOf { it.beratKg }),
                        formatRupiah(list.sumOf { it.total }), ""
                    )
                )
            }
            adapter.submit(daftar)
        }
    }
}
