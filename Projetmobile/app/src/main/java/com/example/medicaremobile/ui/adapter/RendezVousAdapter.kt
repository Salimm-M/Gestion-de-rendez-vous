package com.example.medicaremobile.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.medicaremobile.R
import com.example.medicaremobile.model.RendezVousMobile

class RendezVousAdapter(
    private var rendezVous: List<RendezVousMobile>,
    private val onClick: (RendezVousMobile) -> Unit
) : RecyclerView.Adapter<RendezVousAdapter.RendezVousViewHolder>() {

    class RendezVousViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val date: TextView = view.findViewById(R.id.tvRdvDate)
        val medecin: TextView = view.findViewById(R.id.tvRdvMedecin)
        val motif: TextView = view.findViewById(R.id.tvRdvMotif)
        val statut: TextView = view.findViewById(R.id.tvRdvStatut)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RendezVousViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_rendezvous, parent, false)
        return RendezVousViewHolder(view)
    }

    override fun onBindViewHolder(holder: RendezVousViewHolder, position: Int) {
        val rdv = rendezVous[position]
        holder.date.text = rdv.dateHeure.replace("T", " ")
        holder.medecin.text = "Dr. ${rdv.medecin.prenom.orEmpty()} ${rdv.medecin.nom.orEmpty()}".trim()
        holder.motif.text = rdv.motif?.takeIf { it.isNotBlank() } ?: "Aucun motif"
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
            else -> Triple(rdv.statut, R.drawable.status_confirmed_background, R.color.status_confirmed_text)
        }
        holder.statut.text = statusLabel
        holder.statut.setBackgroundResource(background)
        holder.statut.setTextColor(ContextCompat.getColor(holder.itemView.context, textColor))
        holder.itemView.setOnClickListener { onClick(rdv) }
    }

    override fun getItemCount(): Int = rendezVous.size

    fun updateList(newList: List<RendezVousMobile>) {
        rendezVous = newList
        notifyDataSetChanged()
    }
}
