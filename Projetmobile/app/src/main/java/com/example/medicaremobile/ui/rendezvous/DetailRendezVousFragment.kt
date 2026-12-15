package com.example.medicaremobile.ui.rendezvous

import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.medicaremobile.R
import com.example.medicaremobile.repository.RendezVousRepository
import com.example.medicaremobile.viewmodel.RendezVousViewModel
import com.example.medicaremobile.viewmodel.RendezVousViewModelFactory
import com.google.android.material.button.MaterialButton

class DetailRendezVousFragment : Fragment(R.layout.fragment_detail_rendezvous) {
    private val viewModel: RendezVousViewModel by activityViewModels {
        RendezVousViewModelFactory(RendezVousRepository())
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val tvDate = view.findViewById<TextView>(R.id.tvDetailRdvDate)
        val tvMedecin = view.findViewById<TextView>(R.id.tvDetailRdvMedecin)
        val tvMotif = view.findViewById<TextView>(R.id.tvDetailRdvMotif)
        val tvStatut = view.findViewById<TextView>(R.id.tvDetailRdvStatut)
        val tvOrdonnance = view.findViewById<TextView>(R.id.tvOrdonnanceContent)
        val cardOrdonnance = view.findViewById<View>(R.id.cardOrdonnance)
        val btnCancel = view.findViewById<MaterialButton>(R.id.btnAnnulerRdv)

        viewModel.selectedRendezVous.observe(viewLifecycleOwner) { rdv ->
            if (rdv == null) return@observe
            tvDate.text = rdv.dateHeure.replace("T", " ")
            tvMedecin.text = "Dr. ${rdv.medecin.prenom.orEmpty()} ${rdv.medecin.nom.orEmpty()}"
            tvMotif.text = rdv.motif?.takeIf { it.isNotBlank() } ?: "Aucun motif"
            val (statusLabel, background, textColor) = when (rdv.statut) {
                "EN_ATTENTE" -> Triple(
                    "En attente",
                    R.drawable.status_pending_background,
                    R.color.status_pending_text
                )
                "CONFIRME" -> Triple(
                    "Confirmé",
                    R.drawable.status_confirmed_background,
                    R.color.status_confirmed_text
                )
                "TERMINE" -> Triple(
                    "Terminé",
                    R.drawable.status_done_background,
                    R.color.status_done_text
                )
                "ANNULE" -> Triple(
                    "Annulé",
                    R.drawable.status_cancelled_background,
                    R.color.status_cancelled_text
                )
                else -> Triple(
                    rdv.statut,
                    R.drawable.status_confirmed_background,
                    R.color.status_confirmed_text
                )
            }
            tvStatut.text = statusLabel
            tvStatut.setBackgroundResource(background)
            tvStatut.setTextColor(ContextCompat.getColor(requireContext(), textColor))
            btnCancel.visibility =
                if (rdv.statut == "EN_ATTENTE" || rdv.statut == "CONFIRME")
                    View.VISIBLE else View.GONE
            cardOrdonnance.visibility = View.GONE
            if (rdv.statut == "TERMINE") {
                viewModel.chargerOrdonnance(rdv.id)
            }
            btnCancel.setOnClickListener {
                AlertDialog.Builder(requireContext())
                    .setTitle("Annuler le rendez-vous")
                    .setMessage("Voulez-vous annuler ce rendez-vous ?")
                    .setPositiveButton("Oui") { _, _ ->
                        viewModel.annulerRendezVous(rdv.id)
                    }
                    .setNegativeButton("Non", null)
                    .show()
            }
        }
        viewModel.ordonnance.observe(viewLifecycleOwner) { ordonnance ->
            if (ordonnance == null) {
                cardOrdonnance.visibility = View.GONE
            } else {
                val lignes = ordonnance.medicaments.joinToString("\n\n") { medicament ->
                    buildString {
                        append(medicament.nom)
                        append("\n")
                        append("${medicament.dosage} · ${medicament.frequence} · ${medicament.duree}")
                        if (!medicament.consignes.isNullOrBlank()) {
                            append("\n")
                            append(medicament.consignes)
                        }
                    }
                }
                tvOrdonnance.text = "Émise le ${ordonnance.dateCreation.replace('T', ' ')}\n\n$lignes"
                cardOrdonnance.visibility = View.VISIBLE
            }
        }
        viewModel.success.observe(viewLifecycleOwner) { message ->
            if (message != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                viewModel.clearMessages()
                viewModel.chargerMesRendezVous()
                parentFragmentManager.popBackStack()
            }
        }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (message != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
            }
        }
    }
}
