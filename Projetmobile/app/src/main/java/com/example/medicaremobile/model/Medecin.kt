package com.example.medicaremobile.model

data class Adresse(
    val id: String? = null,
    val adresseComplete: String? = null,
    val delegation: String? = null,
    val gouvernorat: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

data class Medecin(
    val id: String = "",
    val nom: String? = null,
    val prenom: String? = null,
    val specialite: String? = null,
    val email: String? = null,
    val telephone: String? = null,
    val adresse: Adresse? = null
)