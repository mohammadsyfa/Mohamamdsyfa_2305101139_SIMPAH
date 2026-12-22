package com.example.simpah.ui.pengurus

import android.os.Bundle
import android.text.InputType
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentListBinding
import com.example.simpah.model.JenisSampah
import com.example.simpah.ui.warga.BarisAdapter
import com.example.simpah.ui.warga.BarisItem
import com.example.simpah.util.buatFormDialogView
import com.example.simpah.util.buatInput
import com.example.simpah.util.formatRupiah
import com.example.simpah.util.toast

class KelolaHargaFragment : Fragment(R.layout.fragment_list) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentListBinding.bind(view)
        b.tvJudul.text = "Kelola Harga Sampah"
        b.btnTambah.text = "Tambah jenis sampah"
        b.btnTambah.visibility = View.VISIBLE
        b.btnTambah.setOnClickListener { dialogHarga(null) }

        val adapter = BarisAdapter(emptyList()) { item ->
            dialogHarga(Repo.hargaList.find { it.id == item.id })
        }
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter

        Repo.observe(viewLifecycleOwner) {
            adapter.submit(
                Repo.hargaList.map {
                    BarisItem(it.id, it.nama, "Ketuk untuk ubah harga", formatRupiah(it.hargaPerKg) + "/kg", "")
                }
            )
            b.tvKosong.text = "Belum ada jenis sampah. Tambahkan lewat tombol di atas."
            b.tvKosong.visibility = if (Repo.hargaList.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun dialogHarga(jenis: JenisSampah?) {
        val ctx = requireContext()
        val etNama = buatInput(ctx, "Nama jenis sampah", InputType.TYPE_CLASS_TEXT, jenis?.nama ?: "")
        val etHarga = buatInput(
            ctx, "Harga per kg (Rp)", InputType.TYPE_CLASS_NUMBER,
            jenis?.hargaPerKg?.toString() ?: ""
        )
        etNama.isEnabled = jenis == null

        AlertDialog.Builder(ctx)
            .setTitle(if (jenis == null) "Tambah jenis sampah" else "Ubah harga")
            .setView(buatFormDialogView(ctx, etNama, etHarga))
            .setPositiveButton("Simpan") { _, _ ->
                val nama = etNama.text.toString().trim()
                val harga = etHarga.text.toString().toIntOrNull()
                if (nama.isEmpty() || harga == null || harga <= 0) {
                    ctx.toast("Data tidak valid")
                } else {
                    Repo.simpanHarga(nama, harga, jenis?.id)
                    ctx.toast("Harga tersimpan")
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}
