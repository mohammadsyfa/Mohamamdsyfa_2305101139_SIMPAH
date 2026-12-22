package com.example.simpah.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentRegisterBinding
import com.example.simpah.util.toast

class RegisterFragment : Fragment(R.layout.fragment_register) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentRegisterBinding.bind(view)

        b.btnDaftar.setOnClickListener {
            val nama = b.etNama.text.toString().trim()
            val email = b.etEmail.text.toString().trim()
            val alamat = b.etAlamat.text.toString().trim()
            val sandi = b.etPassword.text.toString()
            val ulang = b.etKonfirmasi.text.toString()

            val galat: String? = when {
                nama.isEmpty() || email.isEmpty() || alamat.isEmpty() -> "Lengkapi semua isian"
                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Format email tidak valid"
                sandi.length < 6 -> "Kata sandi minimal 6 karakter"
                sandi != ulang -> "Konfirmasi kata sandi tidak sama"
                else -> null
            }
            if (galat != null) {
                requireContext().toast(galat)
                return@setOnClickListener
            }

            b.btnDaftar.isEnabled = false
            b.btnDaftar.text = "Memproses..."
            Repo.daftar(nama, email, sandi, alamat) { user, pesan ->
                if (this.view == null) return@daftar
                b.btnDaftar.isEnabled = true
                b.btnDaftar.text = "Daftar"
                if (user == null) {
                    requireContext().toast(pesan ?: "Gagal mendaftar")
                } else {
                    requireContext().toast("Akun berhasil dibuat")
                    findNavController().navigate(R.id.action_global_beranda_warga)
                }
            }
        }

        b.btnKembali.setOnClickListener {
            findNavController().popBackStack()
        }
    }
}
