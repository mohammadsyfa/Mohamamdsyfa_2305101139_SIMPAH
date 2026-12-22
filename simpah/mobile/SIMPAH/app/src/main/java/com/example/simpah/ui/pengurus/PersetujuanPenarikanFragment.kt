package com.example.simpah.ui.pengurus

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentListBinding
import com.example.simpah.model.Status
import com.example.simpah.ui.warga.BarisAdapter
import com.example.simpah.ui.warga.keBaris
import com.example.simpah.util.formatRupiah
import com.example.simpah.util.toast

class PersetujuanPenarikanFragment : Fragment(R.layout.fragment_list) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentListBinding.bind(view)
        b.tvJudul.text = "Persetujuan Penarikan"
        val adapter = BarisAdapter(emptyList()) { item -> proses(item.id) }
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter

        Repo.observe(viewLifecycleOwner) {
            val data = Repo.penarikanList
                .filter { it.status == Status.MENUNGGU }
                .reversed()
                .map { it.keBaris(true) }
            adapter.submit(data)
            b.tvKosong.text = "Tidak ada penarikan yang menunggu"
            b.tvKosong.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun proses(id: String) {
        val p = Repo.penarikanList.find { it.id == id } ?: return
        val ctx = requireContext()
        AlertDialog.Builder(ctx)
            .setTitle("Penarikan ${Repo.namaWarga(p.idWarga)}")
            .setMessage("Jumlah: ${formatRupiah(p.jumlah)}\n\nSetujui lalu serahkan uang tunai ke warga.")
            .setPositiveButton("Setujui") { _, _ ->
                Repo.prosesPenarikan(p.id, Status.DISETUJUI)
                ctx.toast("Penarikan disetujui")
            }
            .setNegativeButton("Tolak") { _, _ ->
                Repo.prosesPenarikan(p.id, Status.DITOLAK)
                ctx.toast("Penarikan ditolak, saldo dikembalikan")
            }
            .setNeutralButton("Batal", null)
            .show()
    }
}
