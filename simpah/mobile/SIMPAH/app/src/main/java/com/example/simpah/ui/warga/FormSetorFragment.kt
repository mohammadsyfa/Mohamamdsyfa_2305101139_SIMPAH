package com.example.simpah.ui.warga

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentFormSetorBinding
import com.example.simpah.model.Status
import com.example.simpah.util.formatRupiah
import com.example.simpah.util.toast
import kotlin.math.roundToInt

class FormSetorFragment : Fragment(R.layout.fragment_form_setor) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentFormSetorBinding.bind(view)

        var jumlahJenis = -1
        Repo.observe(viewLifecycleOwner) {
            if (Repo.hargaList.size != jumlahJenis) {
                jumlahJenis = Repo.hargaList.size
                b.acJenis.setAdapter(
                    ArrayAdapter(
                        requireContext(),
                        android.R.layout.simple_list_item_1,
                        Repo.hargaList.map { it.nama }
                    )
                )
            }
        }

        fun berat(): Double? = b.etBerat.text.toString().replace(',', '.').toDoubleOrNull()

        fun estimasi(): Int {
            val kg = berat() ?: return 0
            return (Repo.hargaDari(b.acJenis.text.toString()) * kg).roundToInt()
        }

        fun perbarui() {
            b.tvEstimasi.text = "Perkiraan nilai: " + formatRupiah(estimasi())
        }

        b.acJenis.setOnItemClickListener { _, _, _, _ -> perbarui() }
        b.etBerat.doAfterTextChanged { perbarui() }

        b.btnKirim.setOnClickListener {
            val jenis = b.acJenis.text.toString()
            val kg = berat()
            val idWarga = Repo.penggunaAktif?.id
            if (idWarga == null) {
                requireContext().toast("Sesi habis, silakan masuk lagi")
                return@setOnClickListener
            }
            if (jenis.isEmpty()) {
                requireContext().toast("Pilih jenis sampah dulu")
                return@setOnClickListener
            }
            if (kg == null || kg <= 0) {
                b.etBerat.error = "Isi berat dengan benar"
                return@setOnClickListener
            }
            Repo.tambahSetoran(
                idWarga = idWarga,
                jenis = jenis,
                berat = kg,
                total = estimasi(),
                status = Status.MENUNGGU,
                cara = if (b.rbJemput.isChecked) "Dijemput" else "Antar sendiri",
                catatan = b.etCatatan.text.toString().trim()
            )
            requireContext().toast("Pengajuan terkirim")
            findNavController().popBackStack()
        }
    }
}
