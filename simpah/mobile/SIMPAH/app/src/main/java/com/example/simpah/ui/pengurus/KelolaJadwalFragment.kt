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
import com.example.simpah.model.Jadwal
import com.example.simpah.ui.warga.JadwalAdapter
import com.example.simpah.util.buatFormDialogView
import com.example.simpah.util.buatInput
import com.example.simpah.util.formatTanggal
import com.example.simpah.util.hariIniUtc
import com.example.simpah.util.toast
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointForward
import com.google.android.material.datepicker.MaterialDatePicker

class KelolaJadwalFragment : Fragment(R.layout.fragment_list) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentListBinding.bind(view)
        b.tvJudul.text = "Kelola Jadwal"
        b.btnTambah.text = "Tambah jadwal"
        b.btnTambah.visibility = View.VISIBLE
        b.btnTambah.setOnClickListener { dialogTambah() }

        val adapter = JadwalAdapter(emptyList(), true) { jadwal -> konfirmasiHapus(jadwal) }
        b.rvList.layoutManager = LinearLayoutManager(requireContext())
        b.rvList.adapter = adapter

        Repo.observe(viewLifecycleOwner) {
            adapter.submit(Repo.jadwalList.toList())
            b.tvKosong.text = "Belum ada jadwal"
            b.tvKosong.visibility = if (Repo.jadwalList.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun konfirmasiHapus(j: Jadwal) {
        val ctx = requireContext()
        AlertDialog.Builder(ctx)
            .setTitle("Hapus jadwal?")
            .setMessage("${j.tanggal}\n${j.lokasi}\n${j.keterangan}")
            .setPositiveButton("Hapus") { _, _ ->
                Repo.hapusJadwal(j.id)
                ctx.toast("Jadwal dihapus")
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun konfirmasiHapusLewat() {
        val ctx = requireContext()
        val jumlah = Repo.jadwalLewat().size
        if (jumlah == 0) {
            ctx.toast("Tidak ada jadwal yang sudah lewat")
            return
        }
        AlertDialog.Builder(ctx)
            .setTitle("Hapus jadwal yang sudah lewat?")
            .setMessage("$jumlah jadwal dengan tanggal sebelum hari ini akan dihapus.")
            .setPositiveButton("Hapus") { _, _ ->
                val n = Repo.hapusJadwalLewat()
                ctx.toast("$n jadwal dihapus")
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun dialogTambah() {
        val ctx = requireContext()
        var waktuPilih: Long? = null

        val etTanggal = buatInput(ctx, "Ketuk untuk memilih tanggal", InputType.TYPE_NULL)
        etTanggal.isFocusable = false
        etTanggal.isFocusableInTouchMode = false
        etTanggal.setOnClickListener {
            val batas = CalendarConstraints.Builder()
                .setValidator(DateValidatorPointForward.from(hariIniUtc()))
                .build()
            val picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("Pilih tanggal jadwal")
                .setSelection(waktuPilih ?: hariIniUtc())
                .setCalendarConstraints(batas)
                .build()
            picker.addOnPositiveButtonClickListener { pilihan ->
                waktuPilih = pilihan
                etTanggal.setText(formatTanggal(pilihan))
            }
            picker.show(parentFragmentManager, "pilihTanggal")
        }
        val etLokasi = buatInput(ctx, "Lokasi", InputType.TYPE_CLASS_TEXT, "Balai Desa")
        val etKet = buatInput(ctx, "Keterangan (jam)", InputType.TYPE_CLASS_TEXT, "Jam 08.00 - 11.00")

        val dialog = AlertDialog.Builder(ctx)
            .setTitle("Tambah jadwal")
            .setView(buatFormDialogView(ctx, etTanggal, etLokasi, etKet))
            .setPositiveButton("Simpan", null)
            .setNegativeButton("Batal", null)
            .create()
        dialog.show()

        // Tombol Simpan tidak menutup dialog kalau isian belum lengkap
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val waktu = waktuPilih
            val lokasi = etLokasi.text.toString().trim()
            if (waktu == null) {
                ctx.toast("Pilih tanggal dulu")
            } else if (lokasi.isEmpty()) {
                ctx.toast("Lokasi wajib diisi")
            } else {
                Repo.tambahJadwal(formatTanggal(waktu), waktu, lokasi, etKet.text.toString().trim())
                ctx.toast("Jadwal ditambahkan")
                dialog.dismiss()
            }
        }
    }
}
