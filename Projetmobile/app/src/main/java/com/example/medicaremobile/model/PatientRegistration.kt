package com.example.medicaremobile.model

data class PatientRegistrationRequest(
    val nom: String,
    val prenom: String,
    val email: String,
    val telephone: String,
    val motDePasse: String
)

data class PatientVerificationRequest(
    val token: String
)

data class PatientVerificationResendRequest(
    val email: String
)

data class PatientVerificationResponse(
    val message: String
)