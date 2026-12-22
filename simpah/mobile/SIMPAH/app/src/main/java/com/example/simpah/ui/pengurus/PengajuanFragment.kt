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
import com.example.simpah.model.Status
import com.example.simpah.ui.warga.BarisAdapter
import com.example.simpah.ui.warga.keBaris
import com.example.simpah.util.buatFormDialogView
import com.example.simpah.util.buatInput
import com.example.simpah.util.formatBerat
import com.example.simpah.util.formatRupiah
import com.example.simpah.util.toast
import kotlin.math.roundToInt

class PengajuanFragment : Fragment(R.layout.fragment_list) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentListBinding.bind(view)
        b.tvJudul.text = "Pengajuan Setoran"
        val adapter = BarisAdapter(emptyList()) { item -> verifikasi(item.id) }
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter

        Repo.observe(viewLifecycleOwner) {
            val data = Repo.setoranList
                .filter { it.status == Status.MENUNGGU }
                .reversed()
                .map { it.keBaris(true) }
            adapter.submit(data)
            b.tvKosong.text = if (!Repo.setoranTermuat) "Memuat data..." else "Tidak ada pengajuan yang menunggu"
            b.tvKosong.visibility = if (data.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun verifikasi(id: String) {
        val s = Repo.setoranList.find { it.id == id } ?: return
        val ctx = requireContext()
        val etBerat = buatInput(
            ctx, "Berat sebenarnya (kg)",
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL,
            s.beratKg.toString()
        )
        val catatan = if (s.catatan.isNotBlank()) "\nCatatan: ${s.catatan}" else ""
        AlertDialog.Builder(ctx)
            .setTitle("Verifikasi: ${Repo.namaWarga(s.idWarga)}")
            .setMessage(
                "${s.jenisSampah}\nPerkiraan ${formatBerat(s.beratKg)}, ${s.cara}\n" +
                    "Harga ${formatRupiah(Repo.hargaDari(s.jenisSampah))}/kg$catatan\n\n" +
                    "Timbang lalu isi berat sebenarnya:"
            )
            .setView(buatFormDialogView(ctx, etBerat))
            .setPositiveButton("Konfirmasi") { _, _ ->
                val berat = etBerat.text.toString().replace(',', '.').toDoubleOrNull()
                if (berat == null || berat <= 0) {
                    ctx.toast("Berat tidak valid")
                } else {
                    val total = (Repo.hargaDari(s.jenisSampah) * berat).roundToInt()
                    Repo.konfirmasiSetoran(s.id, berat, total)
                    ctx.toast("Setoran dikonfirmasi, saldo warga bertambah")
                }
            }
            .setNegativeButton("Tolak") { _, _ ->
                Repo.tolakSetoran(s.id)
                ctx.toast("Setoran ditolak")
            }
            .setNeutralButton("Batal", null)
            .show()
    }
}
