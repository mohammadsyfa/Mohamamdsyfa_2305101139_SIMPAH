package com.example.simpah.ui.auth

import android.os.Bundle
import android.text.InputType
import android.util.Patterns
import androidx.appcompat.app.AlertDialog
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.databinding.FragmentLoginBinding
import com.example.simpah.model.Peran
import com.example.simpah.util.buatFormDialogView
import com.example.simpah.util.buatInput
import com.example.simpah.util.toast

class LoginFragment : Fragment(R.layout.fragment_login) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentLoginBinding.bind(view)

        binding.btnMasuk.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val sandi = binding.etPassword.text.toString()
            if (email.isEmpty() || sandi.isEmpty()) {
                requireContext().toast("Isi email dan kata sandi")
                return@setOnClickListener
            }
            binding.btnMasuk.isEnabled = false
            binding.btnMasuk.text = "Memproses..."

            Repo.masuk(email, sandi) { user, pesan ->
                if (this.view == null) return@masuk
                binding.btnMasuk.isEnabled = true
                binding.btnMasuk.text = "Masuk"
                if (user == null) {
                    requireContext().toast(pesan ?: "Gagal masuk")
                } else {
                    val aksi = if (user.peran == Peran.PENGURUS) {
                        R.id.action_global_beranda_pengurus
                    } else {
                        R.id.action_global_beranda_warga
                    }
                    findNavController().navigate(aksi)
                }
            }
        }

        binding.btnLupa.setOnClickListener {
            val ctx = requireContext()
            val et = buatInput(
                ctx, "Email akun",
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                binding.etEmail.text.toString().trim()
            )
            AlertDialog.Builder(ctx)
                .setTitle("Atur ulang kata sandi")
                .setMessage("Tautan atur ulang akan dikirim ke email ini (harus email yang benar-benar ada).")
                .setView(buatFormDialogView(ctx, et))
                .setPositiveButton("Kirim") { _, _ ->
                    val email = et.text.toString().trim()
                    if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                        ctx.toast("Format email tidak valid")
                    } else {
                        Repo.resetSandi(email) { pesan -> ctx.toast(pesan) }
                    }
                }
                .setNegativeButton("Batal", null)
                .show()
        }

        binding.btnDaftar.setOnClickListener {
            findNavController().navigate(R.id.action_login_to_register)
        }
    }
}
