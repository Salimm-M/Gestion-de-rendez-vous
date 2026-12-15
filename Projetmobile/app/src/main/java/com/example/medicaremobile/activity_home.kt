package com.example.medicaremobile

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import com.example.medicaremobile.repository.MedecinRepository
import com.example.medicaremobile.ui.medecin.ListeMedecinsFragment
import com.example.medicaremobile.ui.home.HomeFragment
import com.example.medicaremobile.ui.rendezvous.ListeRendezVousFragment
import com.example.medicaremobile.ui.rendezvous.ListeOrdonnancesFragment
import com.example.medicaremobile.ui.rendezvous.NotificationsFragment
import com.example.medicaremobile.ui.rendezvous.MedicalAssistantFragment
import com.example.medicaremobile.ui.rendezvous.ReservationRendezVousFragment
import com.example.medicaremobile.ui.auth.ProfilFragment
import com.example.medicaremobile.repository.RendezVousRepository
import com.example.medicaremobile.utils.SessionManager
import com.example.medicaremobile.viewmodel.MedecinViewModel
import com.example.medicaremobile.viewmodel.MedecinViewModelFactory
import com.example.medicaremobile.viewmodel.RendezVousViewModel
import com.example.medicaremobile.viewmodel.RendezVousViewModelFactory
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.navigation.NavigationView

class HomeActivity : AppCompatActivity() {

    private val medecinViewModel: MedecinViewModel by viewModels {
        MedecinViewModelFactory(
            MedecinRepository(SessionManager(applicationContext))
        )
    }
    private val rendezVousViewModel: RendezVousViewModel by viewModels {
        RendezVousViewModelFactory(RendezVousRepository())
    }

    private lateinit var drawerLayout: DrawerLayout
    private lateinit var navigationView: NavigationView
    private lateinit var topAppBar: MaterialToolbar
    private lateinit var tvConnectedUser: TextView
    private lateinit var btnLogout: MaterialButton
    private lateinit var tvNotificationBadge: TextView
    private val notificationHandler = Handler(Looper.getMainLooper())
    private val notificationRefresh = object : Runnable {
        override fun run() {
            rendezVousViewModel.chargerCompteurNotifications()
            notificationHandler.postDelayed(this, 30_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        drawerLayout = findViewById(R.id.drawerLayout)
        navigationView = findViewById(R.id.navigationView)
        topAppBar = findViewById(R.id.topAppBar)
        tvConnectedUser = findViewById(R.id.tvConnectedUser)
        btnLogout = findViewById(R.id.btnLogout)
        tvNotificationBadge = findViewById(R.id.tvNotificationBadge)

        findViewById<android.widget.ImageButton>(R.id.btnNotifications).setOnClickListener {
            ouvrirNotifications()
        }
        rendezVousViewModel.notificationsNonLues.observe(this) { nombre ->
            if (nombre > 0) {
                tvNotificationBadge.text = if (nombre > 99) "99+" else nombre.toString()
                tvNotificationBadge.visibility = android.view.View.VISIBLE
            } else {
                tvNotificationBadge.visibility = android.view.View.GONE
            }
        }

        // 1️⃣ Fati7 el menu latéral ki t-enzel 3la icône el toolbar
        topAppBar.setNavigationOnClickListener {
            drawerLayout.openDrawer(GravityCompat.START)
        }

        // 2️⃣ Observation mtaâ esm elli 3mal connexion عبر ViewModel
        medecinViewModel.connectedUserName.observe(this) { userName ->
            tvConnectedUser.text = userName

            val headerView = navigationView.getHeaderView(0)
            headerView?.findViewById<TextView>(R.id.tvHeaderUserName)?.text = userName
        }
        medecinViewModel.loadSessionInfo()

        // 3️⃣ Bouton Logout (y-fassakh el session عبر ViewModel w y-raja3 lel MainActivity)
        btnLogout.setOnClickListener {
            medecinViewModel.logout()
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        // 4️⃣ Navigation bel Menu latéral (kima TP5)[cite: 8, 10]
        navigationView.setNavigationItemSelectedListener { menuItem ->
            when (menuItem.itemId) {
                R.id.nav_accueil -> {
                    topAppBar.title = "Accueil"
                    openFragment(HomeFragment())
                }
                R.id.nav_medecins -> {
                    topAppBar.title = "Médecins"
                    openFragment(ListeMedecinsFragment())
                }
                R.id.nav_rendezvous -> {
                    topAppBar.title = "Rendez-vous"
                    openFragment(ListeRendezVousFragment())
                }
                R.id.nav_ordonnances -> {
                    topAppBar.title = "Mes ordonnances"
                    openFragment(ListeOrdonnancesFragment())
                }
                R.id.nav_notifications -> {
                    topAppBar.title = "Notifications"
                    openFragment(NotificationsFragment())
                }
                R.id.nav_assistant_medical -> {
                    topAppBar.title = "Assistant médical"
                    openFragment(MedicalAssistantFragment())
                }
                R.id.nav_profil -> {
                    topAppBar.title = "Mon profil"
                    openFragment(ProfilFragment())
                }
            }
            drawerLayout.closeDrawer(GravityCompat.START)
            true
        }

        // 5️⃣ Fragment par défaut ki y-od5ol HomeActivity[cite: 8, 10]
        if (savedInstanceState == null) {
            navigationView.setCheckedItem(R.id.nav_accueil)
            openFragment(HomeFragment())
        }
    }

    private fun openFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    fun ouvrirMesRendezVous() {
        supportFragmentManager.popBackStackImmediate(
            null,
            androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE
        )
        topAppBar.title = "Rendez-vous"
        navigationView.setCheckedItem(R.id.nav_rendezvous)
        openFragment(ListeRendezVousFragment())
    }

    fun ouvrirNotifications() {
        supportFragmentManager.popBackStackImmediate(
            null,
            androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE
        )
        topAppBar.title = "Notifications"
        navigationView.setCheckedItem(R.id.nav_notifications)
        openFragment(NotificationsFragment())
    }

    fun ouvrirReservationDepuisAssistant(medecin: com.example.medicaremobile.model.Medecin) {
        rendezVousViewModel.selectMedecin(medecin)
        topAppBar.title = "Réserver avec Dr. ${medecin.prenom.orEmpty()} ${medecin.nom.orEmpty()}".trim()
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, ReservationRendezVousFragment())
            .addToBackStack(null)
            .commit()
    }

    override fun onResume() {
        super.onResume()
        rendezVousViewModel.chargerCompteurNotifications()
        notificationHandler.removeCallbacks(notificationRefresh)
        notificationHandler.postDelayed(notificationRefresh, 30_000)
    }

    override fun onPause() {
        notificationHandler.removeCallbacks(notificationRefresh)
        super.onPause()
    }
}