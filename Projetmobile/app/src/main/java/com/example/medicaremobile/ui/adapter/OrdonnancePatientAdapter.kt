package com.example.medicaremobile.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.medicaremobile.R
import com.example.medicaremobile.model.OrdonnancePatientMobile

class OrdonnancePatientAdapter(
    private var ordonnances: List<OrdonnancePatientMobile>
) : RecyclerView.Adapter<OrdonnancePatientAdapter.OrdonnanceViewHolder>() {

    fun updateList(nouvellesOrdonnances: List<OrdonnancePatientMobile>) {
        ordonnances = nouvellesOrdonnances
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrdonnanceViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ordonnance_patient, parent, false)
        return OrdonnanceViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrdonnanceViewHolder, position: Int) {
        val item = ordonnances[position]
        val medecin = item.rendezVous.medecin
        holder.medecin.text =
            "Dr. ${medecin.prenom.orEmpty()} ${medecin.nom.orEmpty()}".trim()
        holder.date.text = "Consultation : ${item.rendezVous.dateHeure.replace('T', ' ')}"
        holder.emise.text = "Ordonnance du ${item.ordonnance.dateCreation.replace('T', ' ')}"
        holder.medicaments.text = item.ordonnance.medicaments.joinToString("\n\n") { medicament ->
            buildString {
                append(medicament.nom)
                append("\n${medicament.dosage} · ${medicament.frequence} · ${medicament.duree}")
                if (!medicament.consignes.isNullOrBlank()) {
                    append("\n")
                    append(medicament.consignes)
                }
            }
        }
        holder.empty.visibility =
            if (item.ordonnance.medicaments.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun getItemCount(): Int = ordonnances.size

    class OrdonnanceViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val medecin: TextView = view.findViewById(R.id.tvOrdonnanceMedecin)
        val date: TextView = view.findViewById(R.id.tvOrdonnanceConsultation)
        val emise: TextView = view.findViewById(R.id.tvOrdonnanceDate)
        val medicaments: TextView = view.findViewById(R.id.tvOrdonnanceMedicaments)
        val empty: TextView = view.findViewById(R.id.tvOrdonnanceSansMedicaments)
    }
}
