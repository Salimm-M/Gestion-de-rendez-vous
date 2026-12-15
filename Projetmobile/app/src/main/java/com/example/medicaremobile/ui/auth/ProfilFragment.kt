package com.example.medicaremobile.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.medicaremobile.R
import com.example.medicaremobile.repository.RendezVousRepository
import com.example.medicaremobile.viewmodel.RendezVousViewModel
import com.example.medicaremobile.viewmodel.RendezVousViewModelFactory

class ProfilFragment : Fragment(R.layout.fragment_profil) {
    private val viewModel: RendezVousViewModel by activityViewModels {
        RendezVousViewModelFactory(RendezVousRepository())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val progress = view.findViewById<ProgressBar>(R.id.profilProgress)
        val nom = view.findViewById<TextView>(R.id.tvProfilNom)
        val prenom = view.findViewById<TextView>(R.id.tvProfilPrenom)
        val email = view.findViewById<TextView>(R.id.tvProfilEmail)
        val telephone = view.findViewById<TextView>(R.id.tvProfilTelephone)

        viewModel.loading.observe(viewLifecycleOwner) {
            progress.visibility = if (it) View.VISIBLE else View.GONE
        }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (message != null) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
        }
        viewModel.profil.observe(viewLifecycleOwner) { profil ->
            nom.text = profil?.nom?.takeIf { it.isNotBlank() } ?: "Non renseigné"
            prenom.text = profil?.prenom?.takeIf { it.isNotBlank() } ?: "Non renseigné"
            email.text = profil?.email?.takeIf { it.isNotBlank() } ?: "Non renseigné"
            telephone.text = profil?.telephone?.takeIf { it.isNotBlank() } ?: "Non renseigné"
        }
        viewModel.chargerProfil()
    }
}
