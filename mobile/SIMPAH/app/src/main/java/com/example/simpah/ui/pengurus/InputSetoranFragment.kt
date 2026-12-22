package com.example.simpah.ui.pengurus

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentInputSetoranBinding
import com.example.simpah.model.Pengguna
import com.example.simpah.model.Status
import com.example.simpah.util.formatRupiah
import com.example.simpah.util.toast
import kotlin.math.roundToInt

class InputSetoranFragment : Fragment(R.layout.fragment_input_setoran) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentInputSetoranBinding.bind(view)

        fun label(p: Pengguna) = "${p.nama} - ${p.email}"

        var jumlahWarga = -1
        var jumlahJenis = -1
        Repo.observe(viewLifecycleOwner) {
            val warga = Repo.daftarWarga()
            if (warga.size != jumlahWarga) {
                jumlahWarga = warga.size
                b.acWarga.setAdapter(
                    ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, warga.map { label(it) })
                )
            }
            if (Repo.hargaList.size != jumlahJenis) {
                jumlahJenis = Repo.hargaList.size
                b.acJenis.setAdapter(
                    ArrayAdapter(
                        requireContext(), android.R.layout.simple_list_item_1,
                        Repo.hargaList.map { it.nama }
                    )
                )
            }
        }

        fun berat(): Double? = b.etBerat.text.toString().replace(',', '.').toDoubleOrNull()

        fun total(): Int {
            val kg = berat() ?: return 0
            return (Repo.hargaDari(b.acJenis.text.toString()) * kg).roundToInt()
        }

        fun perbarui() {
            b.tvTotal.text = "Total nilai: " + formatRupiah(total())
        }

        b.acJenis.setOnItemClickListener { _, _, _, _ -> perbarui() }
        b.etBerat.doAfterTextChanged { perbarui() }

        b.btnSimpan.setOnClickListener {
            val w = Repo.daftarWarga().find { label(it) == b.acWarga.text.toString() }
            val jenis = b.acJenis.text.toString()
            val kg = berat()
            when {
                w == null -> requireContext().toast("Pilih warga dulu")
                jenis.isEmpty() -> requireContext().toast("Pilih jenis sampah dulu")
                kg == null || kg <= 0 -> {
                    b.etBerat.error = "Isi berat dengan benar"
                }
                else -> {
                    Repo.tambahSetoran(
                        idWarga = w.id,
                        jenis = jenis,
                        berat = kg,
                        total = total(),
                        status = Status.SELESAI
                    )
                    requireContext().toast("Setoran tersimpan, saldo ${w.nama} bertambah")
                    findNavController().popBackStack()
                }
            }
        }
    }
}
