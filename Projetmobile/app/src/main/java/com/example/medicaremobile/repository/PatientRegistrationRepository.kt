package com.example.medicaremobile.repository

import com.example.medicaremobile.model.PatientRegistrationRequest
import com.example.medicaremobile.model.PatientVerificationRequest
import com.example.medicaremobile.model.PatientVerificationResendRequest
import com.example.medicaremobile.network.RetrofitInstance

class PatientRegistrationRepository {
    suspend fun inscrire(request: PatientRegistrationRequest) =
        RetrofitInstance.api.inscrirePatient(request)

    suspend fun renvoyerVerification(email: String) =
        RetrofitInstance.api.renvoyerVerificationPatient(
            PatientVerificationResendRequest(email)
        )

    suspend fun verifierEmail(token: String) =
        RetrofitInstance.api.verifierEmailPatient(PatientVerificationRequest(token))
}