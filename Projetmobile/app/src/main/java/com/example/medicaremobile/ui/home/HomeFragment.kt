package com.example.medicaremobile.ui.home

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.medicaremobile.R
import com.example.medicaremobile.repository.RendezVousRepository
import com.example.medicaremobile.ui.medecin.ListeMedecinsFragment
import com.example.medicaremobile.ui.rendezvous.ListeRendezVousFragment
import com.example.medicaremobile.ui.rendezvous.MedicalAssistantFragment
import com.example.medicaremobile.viewmodel.RendezVousViewModel
import com.example.medicaremobile.viewmodel.RendezVousViewModelFactory
import com.google.android.material.button.MaterialButton

class HomeFragment : Fragment(R.layout.fragment_home) {
    private val viewModel: RendezVousViewModel by activityViewModels {
        RendezVousViewModelFactory(RendezVousRepository())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val tvWelcome = view.findViewById<TextView>(R.id.tvHomeWelcome)
        val tvNext = view.findViewById<TextView>(R.id.tvHomeNextRdv)
        val progress = view.findViewById<ProgressBar>(R.id.homeProgress)
        val btnDoctors = view.findViewById<MaterialButton>(R.id.btnHomeDoctors)
        val btnAppointments = view.findViewById<MaterialButton>(R.id.btnHomeAppointments)
        val btnAssistant = view.findViewById<MaterialButton>(R.id.btnHomeMedicalAssistant)

        viewModel.loading.observe(viewLifecycleOwner) { progress.visibility = if (it) View.VISIBLE else View.GONE }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (message != null) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
        }
        viewModel.profil.observe(viewLifecycleOwner) { profil ->
            tvWelcome.text = "Bienvenue ${profil?.prenom.orEmpty()} ${profil?.nom.orEmpty()}".trim()
        }
        viewModel.mesRendezVous.observe(viewLifecycleOwner) { rendezVous ->
            val prochain = rendezVous
                .filter { it.statut == "EN_ATTENTE" || it.statut == "CONFIRME" }
                .sortedBy { it.dateHeure }
                .firstOrNull()
            tvNext.text = if (prochain == null) {
                "Aucun rendez-vous à venir"
            } else {
                "${prochain.dateHeure.replace("T", " ")} — Dr. ${prochain.medecin.prenom.orEmpty()} ${prochain.medecin.nom.orEmpty()}"
            }
        }

        btnDoctors.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ListeMedecinsFragment())
                .addToBackStack(null)
                .commit()
        }
        btnAppointments.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ListeRendezVousFragment())
                .addToBackStack(null)
                .commit()
        }
        btnAssistant.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, MedicalAssistantFragment())
                .addToBackStack(null)
                .commit()
        }

        viewModel.chargerProfil()
        viewModel.chargerMesRendezVous()
    }
}
