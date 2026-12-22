package com.example.simpah

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.navOptions
import androidx.navigation.ui.setupWithNavController
import com.example.simpah.data.Repo
import com.example.simpah.model.Peran
import com.example.simpah.util.toast
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private val izinNotifikasi =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        Repo.appContext = applicationContext
        Repo.onGalat = { pesan -> toast(pesan) }

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            izinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val navHost = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val nav = navHost.navController

        val navWarga = findViewById<BottomNavigationView>(R.id.bottomNavWarga)
        val navPengurus = findViewById<BottomNavigationView>(R.id.bottomNavPengurus)

        navWarga.setupWithNavController(nav)
        navPengurus.setupWithNavController(nav)
        pasangTab(navWarga, nav, R.id.berandaWargaFragment)
        pasangTab(navPengurus, nav, R.id.berandaPengurusFragment)

        val tabWarga = setOf(
            R.id.berandaWargaFragment, R.id.jadwalFragment,
            R.id.riwayatFragment, R.id.profilFragment
        )
        val tabPengurus = setOf(
            R.id.berandaPengurusFragment, R.id.pengajuanFragment,
            R.id.dataWargaFragment, R.id.profilFragment
        )

        nav.addOnDestinationChangedListener { _, destination, _ ->
            val peran = Repo.penggunaAktif?.peran
            navWarga.isVisible = peran == Peran.WARGA && destination.id in tabWarga
            navPengurus.isVisible = peran == Peran.PENGURUS && destination.id in tabPengurus
        }
    }

    private fun pasangTab(bnv: BottomNavigationView, nav: NavController, rootId: Int) {
        bnv.setOnItemSelectedListener { item ->
            if (item.itemId == rootId) {
                nav.popBackStack(rootId, false)
            } else {
                nav.navigate(item.itemId, null, navOptions {
                    popUpTo(rootId)
                    launchSingleTop = true
                })
            }
            true
        }
    }
}
