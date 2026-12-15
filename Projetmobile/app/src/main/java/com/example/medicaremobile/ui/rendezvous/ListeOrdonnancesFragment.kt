package com.example.medicaremobile.ui.rendezvous

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.medicaremobile.R
import com.example.medicaremobile.repository.RendezVousRepository
import com.example.medicaremobile.ui.adapter.OrdonnancePatientAdapter
import com.example.medicaremobile.viewmodel.RendezVousViewModel
import com.example.medicaremobile.viewmodel.RendezVousViewModelFactory

class ListeOrdonnancesFragment : Fragment(R.layout.fragment_liste_ordonnances) {
    private val viewModel: RendezVousViewModel by activityViewModels {
        RendezVousViewModelFactory(RendezVousRepository())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val progress = view.findViewById<ProgressBar>(R.id.ordonnancesProgress)
        val empty = view.findViewById<TextView>(R.id.tvOrdonnancesEmpty)
        val recycler = view.findViewById<RecyclerView>(R.id.recyclerOrdonnances)
        val adapter = OrdonnancePatientAdapter(emptyList())

        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter

        viewModel.loading.observe(viewLifecycleOwner) { loading ->
            progress.visibility = if (loading) View.VISIBLE else View.GONE
        }
        viewModel.mesOrdonnances.observe(viewLifecycleOwner) { ordonnances ->
            adapter.updateList(ordonnances)
            empty.visibility = if (ordonnances.isEmpty()) View.VISIBLE else View.GONE
            recycler.visibility = if (ordonnances.isEmpty()) View.GONE else View.VISIBLE
        }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (message != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                viewModel.clearMessages()
            }
        }

        viewModel.chargerMesOrdonnances()
    }
}
