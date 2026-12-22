package com.example.simpah.ui.auth

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.simpah.R
import com.example.simpah.data.Repo
import com.example.simpah.model.Peran
import com.google.firebase.auth.FirebaseAuth

class SplashFragment : Fragment(R.layout.fragment_splash) {

    private val handler = Handler(Looper.getMainLooper())

    private fun aman(): Boolean = view != null && isAdded && !parentFragmentManager.isStateSaved

    private fun keLogin() {
        if (aman()) findNavController().navigate(R.id.action_splash_to_login)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid == null) {
            handler.postDelayed({ keLogin() }, 1500)
        } else {
            // Sudah pernah login: muat profil lalu langsung ke beranda sesuai peran
            Repo.muatProfil(uid) { p ->
                if (!aman()) return@muatProfil
                if (p == null) {
                    Repo.keluar()
                    keLogin()
                } else {
                    val aksi = if (p.peran == Peran.PENGURUS) {
                        R.id.action_global_beranda_pengurus
                    } else {
                        R.id.action_global_beranda_warga
                    }
                    findNavController().navigate(aksi)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        handler.removeCallbacksAndMessages(null)
    }
}
