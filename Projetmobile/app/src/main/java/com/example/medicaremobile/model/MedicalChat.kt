package com.example.medicaremobile.model

data class MedicalChatTurn(
    val role: String,
    val content: String
)

data class MedicalChatRequest(
    val message: String,
    val history: List<MedicalChatTurn>
)

data class DoctorRecommendation(
    val id: String,
    val nom: String?,
    val prenom: String?,
    val specialite: String?,
    val telephone: String?,
    val adresseComplete: String?,
    val gouvernorat: String?,
    val delegation: String?,
    val latitude: Double?,
    val longitude: Double?,
    val prochainCreneau: String?
)

data class MedicalChatResponse(
    val message: String,
    val evaluationComplete: Boolean,
    val pistesPossibles: List<String>,
    val specialite: String?,
    val urgence: String,
    val questionSuivante: String,
    val urgenceVitale: Boolean,
    val medecins: List<DoctorRecommendation>
)

data class MedicalChatMessage(
    val role: String,
    val text: String,
    val response: MedicalChatResponse? = null
)
