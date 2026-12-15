package com.example.medicaremobile.ui.rendezvous

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.medicaremobile.HomeActivity
import com.example.medicaremobile.R
import com.example.medicaremobile.model.CreerRendezVousRequest
import com.example.medicaremobile.model.Medecin
import com.example.medicaremobile.repository.RendezVousRepository
import com.example.medicaremobile.viewmodel.RendezVousViewModel
import com.example.medicaremobile.viewmodel.RendezVousViewModelFactory
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ReservationRendezVousFragment : Fragment(R.layout.fragment_reservation_rendezvous) {
    private val viewModel: RendezVousViewModel by activityViewModels {
        RendezVousViewModelFactory(RendezVousRepository())
    }

    private var medecin: Medecin? = null
    private var selectedDate: String? = null
    private var selectedSlot: String? = null
    private var availableSlots: List<String> = emptyList()
    private val dates = mutableListOf<Pair<String, Calendar>>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        medecin = viewModel.selectedMedecin.value
        val doctor = medecin
        if (doctor == null) {
            view.findViewById<TextView>(R.id.tvReservationError).apply {
                text = "Impossible de charger le médecin. Revenez à sa fiche et réessayez."
                visibility = View.VISIBLE
            }
            view.findViewById<MaterialButton>(R.id.btnConfirmerReservation).isEnabled = false
            return
        }

        val dateOptions = view.findViewById<LinearLayout>(R.id.layoutReservationDates)
        val slotsContainer = view.findViewById<LinearLayout>(R.id.layoutReservationSlots)
        val progress = view.findViewById<ProgressBar>(R.id.reservationProgress)
        val emptyMessage = view.findViewById<TextView>(R.id.tvAucunCreneau)
        val errorMessage = view.findViewById<TextView>(R.id.tvReservationError)
        val selectedSummary = view.findViewById<TextView>(R.id.tvCreneauSelectionne)
        val motifInput = view.findViewById<TextInputEditText>(R.id.etMotifReservation)
        val confirmButton = view.findViewById<MaterialButton>(R.id.btnConfirmerReservation)

        val fullName = listOfNotNull(
            doctor.prenom?.trim()?.takeIf { it.isNotBlank() },
            doctor.nom?.trim()?.takeIf { it.isNotBlank() }
        ).joinToString(" ").ifBlank { "Médecin" }
        view.findViewById<TextView>(R.id.tvReservationMedecin).text = "Dr. $fullName"
        view.findViewById<TextView>(R.id.tvReservationSpecialite).text =
            doctor.specialite?.takeIf { it.isNotBlank() } ?: "Spécialité non définie"

        viewModel.clearMessages()
        prepareDates(dateOptions, doctor)

        viewModel.disponibilites.observe(viewLifecycleOwner) { jours ->
            availableSlots = jours
                .firstOrNull { it.date == selectedDate }
                ?.creneauxDisponibles
                .orEmpty()
            selectedSlot = null
            selectedSummary.text = "Aucun créneau sélectionné"
            confirmButton.isEnabled = false
            afficherCreneaux(slotsContainer, availableSlots)
            emptyMessage.visibility =
                if (availableSlots.isEmpty() && progress.visibility != View.VISIBLE) View.VISIBLE else View.GONE
        }

        viewModel.loading.observe(viewLifecycleOwner) { loading ->
            progress.visibility = if (loading) View.VISIBLE else View.GONE
            if (loading) {
                emptyMessage.visibility = View.GONE
                slotsContainer.visibility = View.GONE
            } else {
                slotsContainer.visibility = if (availableSlots.isEmpty()) View.GONE else View.VISIBLE
                emptyMessage.visibility = if (availableSlots.isEmpty()) View.VISIBLE else View.GONE
            }
            confirmButton.isEnabled = selectedSlot != null && !loading
        }

        viewModel.error.observe(viewLifecycleOwner) { message ->
            if (message != null) {
                errorMessage.text = message
                errorMessage.visibility = View.VISIBLE
            } else {
                errorMessage.visibility = View.GONE
            }
        }

        viewModel.success.observe(viewLifecycleOwner) { message ->
            if (message != null) {
                viewModel.clearMessages()
                (activity as? HomeActivity)?.ouvrirMesRendezVous()
            }
        }

        confirmButton.setOnClickListener {
            val dateHeure = selectedSlot ?: return@setOnClickListener
            confirmButton.isEnabled = false
            viewModel.creerRendezVous(
                CreerRendezVousRequest(
                    medecinId = doctor.id,
                    dateHeure = dateHeure,
                    motif = motifInput.text?.toString()?.trim()?.takeIf { it.isNotBlank() }
                )
            )
        }
    }

    private fun prepareDates(container: LinearLayout, doctor: Medecin) {
        val today = Calendar.getInstance()
        repeat(14) { index ->
            val date = (today.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, index + 1)
            }
            val apiDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date.time)
            dates.add(apiDate to date)
        }
        selectedDate = dates.firstOrNull()?.first
        afficherDates(container, doctor)
        selectedDate?.let { viewModel.chargerDisponibilites(doctor.id, it, it) }
    }

    private fun afficherDates(container: LinearLayout, doctor: Medecin) {
        container.removeAllViews()
        dates.forEach { (apiDate, date) ->
            val button = MaterialButton(requireContext()).apply {
                val day = SimpleDateFormat("EEE", Locale.FRANCE)
                    .format(date.time)
                    .replaceFirstChar { it.titlecase(Locale.FRANCE) }
                val number = SimpleDateFormat("dd", Locale.FRANCE).format(date.time)
                text = "$day\n$number"
                textSize = 12f
                isAllCaps = false
                insetTop = 0
                insetBottom = 0
                cornerRadius = dp(14)
                setOnClickListener {
                    if (selectedDate == apiDate) return@setOnClickListener
                    selectedDate = apiDate
                    selectedSlot = null
                    availableSlots = emptyList()
                    view?.findViewById<LinearLayout>(R.id.layoutReservationSlots)?.apply {
                        removeAllViews()
                        visibility = View.GONE
                    }
                    view?.findViewById<TextView>(R.id.tvAucunCreneau)?.visibility = View.GONE
                    view?.findViewById<TextView>(R.id.tvCreneauSelectionne)?.text =
                        "Aucun créneau sélectionné"
                    view?.findViewById<MaterialButton>(R.id.btnConfirmerReservation)?.isEnabled = false
                    viewModel.clearMessages()
                    afficherDates(container, doctor)
                    viewModel.chargerDisponibilites(doctor.id, apiDate, apiDate)
                }
            }
            styliserBoutonDate(button, apiDate == selectedDate)
            val params = LinearLayout.LayoutParams(dp(72), dp(64)).apply {
                marginEnd = dp(8)
            }
            container.addView(button, params)
        }
    }

    private fun afficherCreneaux(container: LinearLayout, slots: List<String>) {
        container.removeAllViews()
        if (slots.isEmpty()) {
            container.visibility = View.GONE
            return
        }

        slots.forEachIndexed { index, slot ->
            if (index % 2 == 0) {
                container.addView(LinearLayout(requireContext()).apply {
                    orientation = LinearLayout.HORIZONTAL
                })
            }
            val row = container.getChildAt(container.childCount - 1) as LinearLayout
            val button = MaterialButton(requireContext()).apply {
                text = slot.substringAfter('T', slot).take(5)
                textSize = 14f
                isAllCaps = false
                insetTop = 0
                insetBottom = 0
                cornerRadius = dp(12)
                setOnClickListener {
                    selectedSlot = slot
                    view?.findViewById<TextView>(R.id.tvCreneauSelectionne)?.text =
                        "Créneau choisi : ${slot.substringAfter('T', slot).take(5)}"
                    view?.findViewById<MaterialButton>(R.id.btnConfirmerReservation)?.isEnabled = true
                    afficherCreneaux(container, slots)
                }
            }
            styliserBoutonCreneau(button, slot == selectedSlot)
            val params = LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                if (index % 2 == 0) marginEnd = dp(6) else marginStart = dp(6)
                bottomMargin = dp(10)
            }
            row.addView(button, params)
        }
    }

    private fun styliserBoutonDate(button: MaterialButton, selected: Boolean) {
        val color = ContextCompat.getColor(
            requireContext(),
            if (selected) R.color.primary else R.color.surface
        )
        button.backgroundTintList = ColorStateList.valueOf(color)
        button.setTextColor(
            ContextCompat.getColor(
                requireContext(),
                if (selected) R.color.white else R.color.text_primary
            )
        )
        button.strokeWidth = dp(1)
        button.strokeColor = ColorStateList.valueOf(
            ContextCompat.getColor(
                requireContext(),
                if (selected) R.color.primary else R.color.border
            )
        )
    }

    private fun styliserBoutonCreneau(button: MaterialButton, selected: Boolean) {
        button.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(
                requireContext(),
                if (selected) R.color.primary_soft else R.color.surface
            )
        )
        button.setTextColor(
            ContextCompat.getColor(requireContext(), R.color.primary)
        )
        button.strokeWidth = dp(if (selected) 2 else 1)
        button.strokeColor = ColorStateList.valueOf(
            ContextCompat.getColor(
                requireContext(),
                if (selected) R.color.primary else R.color.border
            )
        )
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
