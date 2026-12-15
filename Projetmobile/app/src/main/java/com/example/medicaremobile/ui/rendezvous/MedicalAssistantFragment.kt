package com.example.medicaremobile.ui.rendezvous

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.medicaremobile.HomeActivity
import com.example.medicaremobile.R
import com.example.medicaremobile.model.Adresse
import com.example.medicaremobile.model.DoctorRecommendation
import com.example.medicaremobile.model.Medecin
import com.example.medicaremobile.model.MedicalChatMessage
import com.example.medicaremobile.viewmodel.MedicalChatViewModel
import com.example.medicaremobile.viewmodel.MedicalChatViewModelFactory
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.appbar.MaterialToolbar

class MedicalAssistantFragment : Fragment(R.layout.fragment_medical_assistant) {
    private val viewModel: MedicalChatViewModel by activityViewModels {
        MedicalChatViewModelFactory()
    }

    private lateinit var messagesContainer: LinearLayout
    private lateinit var conversationScroll: ScrollView
    private lateinit var progress: ProgressBar
    private lateinit var sendButton: MaterialButton
    private lateinit var messageInput: EditText

    override fun onResume() {
        super.onResume()
        activity?.findViewById<MaterialToolbar>(R.id.topAppBar)?.title = "Assistant médical"
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        messagesContainer = view.findViewById(R.id.medicalChatMessages)
        conversationScroll = view.findViewById(R.id.medicalChatScroll)
        progress = view.findViewById(R.id.medicalChatProgress)
        sendButton = view.findViewById(R.id.btnMedicalChatSend)
        messageInput = view.findViewById(R.id.etMedicalChatMessage)
        val error = view.findViewById<TextView>(R.id.tvMedicalChatError)

        view.findViewById<MaterialButton>(R.id.btnNewMedicalConsultation)
            .setOnClickListener { viewModel.nouvelleConsultation() }
        sendButton.setOnClickListener {
            val text = messageInput.text?.toString().orEmpty().trim()
            if (text.isNotBlank()) {
                viewModel.envoyer(text)
                messageInput.text?.clear()
            }
        }

        viewModel.messages.observe(viewLifecycleOwner) { messages ->
            afficherMessages(messages)
            conversationScroll.post { conversationScroll.fullScroll(View.FOCUS_DOWN) }
        }
        viewModel.loading.observe(viewLifecycleOwner) { loading ->
            progress.visibility = if (loading) View.VISIBLE else View.GONE
            sendButton.isEnabled = !loading
            messageInput.isEnabled = !loading
        }
        viewModel.error.observe(viewLifecycleOwner) { message ->
            error.text = message.orEmpty()
            error.visibility = if (message.isNullOrBlank()) View.GONE else View.VISIBLE
        }
    }

    private fun afficherMessages(messages: List<MedicalChatMessage>) {
        messagesContainer.removeAllViews()
        messages.forEach { message ->
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                gravity = if (message.role == "USER") Gravity.END else Gravity.START
                setPadding(dp(2), dp(4), dp(2), dp(4))
            }
            val bubble = TextView(requireContext()).apply {
                text = message.text
                textSize = 14f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                setPadding(dp(14), dp(11), dp(14), dp(11))
                maxWidth = (resources.displayMetrics.widthPixels * 0.82f).toInt()
                setBackgroundResource(
                    if (message.role == "USER") {
                        R.drawable.medical_chat_user_bubble
                    } else {
                        R.drawable.medical_chat_assistant_bubble
                    }
                )
            }
            row.addView(bubble)

            val response = message.response
            if (message.role == "ASSISTANT" && response != null) {
                if (response.questionSuivante.isNotBlank()
                    && !message.text.contains(response.questionSuivante, ignoreCase = true)
                ) {
                    row.addView(
                        label(
                            response.questionSuivante,
                            color = R.color.text_primary
                        ).apply { setPadding(dp(8), dp(6), dp(8), dp(6)) }
                    )
                }
                if (response.urgence == "RAPIDE" || response.urgence == "URGENCE") {
                    row.addView(TextView(requireContext()).apply {
                        text = if (response.urgenceVitale) {
                            "URGENCE — Demandez immédiatement une aide médicale"
                        } else {
                            "CONSULTATION RAPIDE RECOMMANDÉE"
                        }
                        textSize = 13f
                        setTextColor(
                            ContextCompat.getColor(
                                requireContext(),
                                R.color.status_cancelled_text
                            )
                        )
                        setPadding(dp(8), dp(8), dp(8), dp(4))
                    })
                }
                if (response.pistesPossibles.isNotEmpty()) {
                    row.addView(TextView(requireContext()).apply {
                        text = "Pistes possibles (non confirmées) :\n• " +
                            response.pistesPossibles.joinToString("\n• ")
                        textSize = 13f
                        setTextColor(
                            ContextCompat.getColor(requireContext(), R.color.text_secondary)
                        )
                        setPadding(dp(8), dp(6), dp(8), dp(6))
                    })
                }
                if (response.evaluationComplete && !response.specialite.isNullOrBlank()) {
                    row.addView(
                        label(
                            "Spécialité suggérée : ${response.specialite}",
                            color = R.color.primary
                        ).apply { setPadding(dp(8), dp(6), dp(8), dp(6)) }
                    )
                }
                response.medecins.forEach { doctor ->
                    row.addView(creerCarteMedecin(doctor))
                }
                if (response.evaluationComplete && response.specialite != null
                    && response.medecins.isEmpty() && !response.urgenceVitale
                ) {
                    row.addView(TextView(requireContext()).apply {
                        text = "Spécialité suggérée : ${response.specialite}. " +
                            "Aucun médecin actif de cette spécialité n’est actuellement proposé."
                        textSize = 13f
                        setTextColor(
                            ContextCompat.getColor(requireContext(), R.color.text_secondary)
                        )
                        setPadding(dp(8), dp(6), dp(8), dp(6))
                    })
                }
            }
            messagesContainer.addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
    }

    private fun creerCarteMedecin(doctor: DoctorRecommendation): View {
        val card = MaterialCardView(requireContext()).apply {
            radius = dp(14).toFloat()
            cardElevation = 0f
            strokeWidth = dp(1)
            strokeColor = ContextCompat.getColor(requireContext(), R.color.border)
            setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface))
        }
        val content = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(14))
        }
        val name = listOfNotNull(
            doctor.prenom?.takeIf { it.isNotBlank() },
            doctor.nom?.takeIf { it.isNotBlank() }
        ).joinToString(" ").ifBlank { "Médecin" }
        content.addView(label("Dr. $name", bold = true, color = R.color.text_primary))
        content.addView(
            label(
                doctor.specialite?.takeIf { it.isNotBlank() } ?: "Spécialité non précisée",
                color = R.color.primary
            )
        )
        val address = listOfNotNull(
            doctor.adresseComplete,
            doctor.delegation,
            doctor.gouvernorat
        ).filter { it.isNotBlank() }.joinToString(", ")
        if (address.isNotBlank()) {
            content.addView(label(address, color = R.color.text_secondary))
        }
        doctor.telephone?.takeIf { it.isNotBlank() }?.let {
            content.addView(label("Téléphone : $it", color = R.color.text_secondary))
        }
        val nextSlot = doctor.prochainCreneau
        content.addView(
            label(
                if (nextSlot.isNullOrBlank()) {
                    "Aucun créneau disponible dans les 14 prochains jours"
                } else {
                    "Prochain créneau : ${nextSlot.replace('T', ' ')}"
                },
                color = R.color.text_secondary
            )
        )
        val bookButton = MaterialButton(requireContext()).apply {
            text = "Choisir un rendez-vous"
            isAllCaps = false
            setOnClickListener {
                val medecin = doctor.toMedecin()
                (activity as? HomeActivity)?.ouvrirReservationDepuisAssistant(medecin)
            }
        }
        content.addView(bookButton)
        card.addView(content)
        card.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(8)
            bottomMargin = dp(4)
        }
        return card
    }

    private fun DoctorRecommendation.toMedecin(): Medecin = Medecin(
        id = id,
        nom = nom,
        prenom = prenom,
        specialite = specialite,
        telephone = telephone,
        adresse = Adresse(
            adresseComplete = adresseComplete,
            gouvernorat = gouvernorat,
            delegation = delegation,
            latitude = latitude,
            longitude = longitude
        )
    )

    private fun label(textValue: String, bold: Boolean = false, color: Int): TextView =
        TextView(requireContext()).apply {
            text = textValue
            textSize = 13f
            setTextColor(ContextCompat.getColor(requireContext(), color))
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(3), 0, dp(3))
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
