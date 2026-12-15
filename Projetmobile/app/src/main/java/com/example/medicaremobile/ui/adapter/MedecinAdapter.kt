package com.example.medicaremobile.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.medicaremobile.R
import com.example.medicaremobile.model.Medecin
import java.util.Locale

class MedecinAdapter(
    private var medecinsList: List<Medecin>,
    private var distancesKm: Map<String, Double> = emptyMap(),
    private val onItemClick: (Medecin) -> Unit
) : RecyclerView.Adapter<MedecinAdapter.MedecinViewHolder>() {

    class MedecinViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvInitiales: TextView = itemView.findViewById(R.id.tvInitiales)
        val tvNom: TextView = itemView.findViewById(R.id.tvNomMedecin)
        val tvSpecialite: TextView = itemView.findViewById(R.id.tvSpecialite)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedecinViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_medecin, parent, false)
        return MedecinViewHolder(view)
    }

    override fun onBindViewHolder(holder: MedecinViewHolder, position: Int) {
        val medecin = medecinsList[position]

        val nomClean = medecin.nom?.trim().orEmpty()
        val prenomClean = medecin.prenom?.trim().orEmpty()

        val fullName = listOf(nomClean, prenomClean)
            .filter { it.isNotBlank() }
            .joinToString(" ")

        val initials = listOfNotNull(
            nomClean.firstOrNull()?.uppercaseChar(),
            prenomClean.firstOrNull()?.uppercaseChar()
        ).joinToString("").ifBlank { "DR" }

        val specText = medecin.specialite
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: "Spécialité non définie"

        val govText = medecin.adresse?.gouvernorat
            ?.trim()
            ?.takeIf { it.isNotBlank() }

        val distText = distancesKm[medecin.id]?.let { km ->
            if (km < 1.0) {
                "${(km * 1000).toInt()} m"
            } else {
                String.format(Locale.US, "%.1f km", km)
            }
        }

        val sousTitre = listOfNotNull(specText, govText, distText).joinToString(" • ")

        holder.tvInitiales.text = initials
        holder.tvNom.text = if (fullName.isNotBlank()) "Dr. $fullName" else "Médecin"
        holder.tvSpecialite.text = sousTitre

        holder.itemView.setOnClickListener {
            onItemClick(medecin)
        }
    }

    override fun getItemCount(): Int = medecinsList.size

    fun updateList(newList: List<Medecin>, newDistancesKm: Map<String, Double> = emptyMap()) {
        medecinsList = newList
        distancesKm = newDistancesKm
        notifyDataSetChanged()
    }
}