package com.example.medicaremobile.ui.rendezvous

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medicaremobile.R
import com.example.medicaremobile.model.RendezVousMobile
import com.example.medicaremobile.repository.RendezVousRepository
import com.example.medicaremobile.ui.adapter.RendezVousAdapter
import com.example.medicaremobile.viewmodel.RendezVousViewModel
import com.example.medicaremobile.viewmodel.RendezVousViewModelFactory

class ListeRendezVousFragment : Fragment(R.layout.fragment_liste_rendezvous) {
    private val viewModel: RendezVousViewModel by activityViewModels {
        RendezVousViewModelFactory(RendezVousRepository())
    }
    private lateinit var adapter: RendezVousAdapter
    private var rendezVous: List<RendezVousMobile> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val recycler = view.findViewById<RecyclerView>(R.id.recyclerRendezVous)
        val spinner = view.findViewById<Spinner>(R.id.spinnerStatutRdv)
        val progress = view.findViewById<ProgressBar>(R.id.rdvProgress)
        val empty = view.findViewById<TextView>(R.id.tvRdvEmpty)

        recycler.layoutManager = LinearLayoutManager(requireContext())
        adapter = RendezVousAdapter(emptyList()) { rdv ->
            viewModel.chargerDetailRendezVous(rdv.id)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, DetailRendezVousFragment())
                .addToBackStack(null)
                .commit()
        }
        recycler.adapter = adapter

        val statuts = listOf("Tous", "À venir", "En attente", "Confirmés", "Terminés", "Annulés")
        spinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, statuts)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                appliquerFiltre(statuts[position])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        viewModel.loading.observe(viewLifecycleOwner) {
            progress.visibility = if (it) View.VISIBLE else View.GONE
        }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (message != null) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
        }
        viewModel.mesRendezVous.observe(viewLifecycleOwner) { liste ->
            rendezVous = liste
            appliquerFiltre(spinner.selectedItem?.toString() ?: "Tous")
        }
        viewModel.chargerMesRendezVous()
    }

    private fun appliquerFiltre(filtre: String) {
        val filtered = when (filtre) {
            "À venir" -> rendezVous.filter {
                (it.statut == "EN_ATTENTE" || it.statut == "CONFIRME")
                        && it.dateHeure >= java.time.LocalDateTime.now().toString().substring(0, 19)
            }
            "En attente" -> rendezVous.filter { it.statut == "EN_ATTENTE" }
            "Confirmés" -> rendezVous.filter { it.statut == "CONFIRME" }
            "Terminés" -> rendezVous.filter { it.statut == "TERMINE" }
            "Annulés" -> rendezVous.filter { it.statut == "ANNULE" }
            else -> rendezVous
        }
        adapter.updateList(filtered)
        view?.findViewById<TextView>(R.id.tvRdvEmpty)?.visibility =
            if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }
}
