package com.example.medicaremobile.model

data class CreerRendezVousRequest(
    val medecinId: String,
    val dateHeure: String,
    val motif: String?
)

data class DisponibiliteJour(
    val date: String,
    val creneauxDisponibles: List<String>
)

data class PatientProfil(
    val id: String,
    val nom: String?,
    val prenom: String?,
    val email: String?,
    val telephone: String?
)

data class OrdonnanceMobile(
    val id: String,
    val dateCreation: String,
    val medicaments: List<MedicamentOrdonnanceMobile>
)

data class MedicamentOrdonnanceMobile(
    val id: String,
    val nom: String,
    val dosage: String,
    val frequence: String,
    val duree: String,
    val consignes: String?
)

data class NotificationMobile(
    val id: String,
    val message: String,
    val dateCreation: String,
    val destinataireId: String,
    val type: String,
    val lue: Boolean,
    val rendezVousId: String
)

data class NotificationUnreadCount(
    val nonLues: Int
)

data class OrdonnancePatientMobile(
    val rendezVous: RendezVousMobile,
    val ordonnance: OrdonnanceMobile
)

data class RendezVousMobile(
    val id: String,
    val dateHeure: String,
    val motif: String?,
    val statut: String,
    val medecin: Medecin
)
