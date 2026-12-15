package com.example.medicaremobile.network

import com.example.medicaremobile.model.Medecin
import com.example.medicaremobile.model.CreerRendezVousRequest
import com.example.medicaremobile.model.DisponibiliteJour
import com.example.medicaremobile.model.PatientProfil
import com.example.medicaremobile.model.OrdonnanceMobile
import com.example.medicaremobile.model.NotificationMobile
import com.example.medicaremobile.model.NotificationUnreadCount
import com.example.medicaremobile.model.MedicalChatRequest
import com.example.medicaremobile.model.MedicalChatResponse
import com.example.medicaremobile.model.PatientRegistrationRequest
import com.example.medicaremobile.model.PatientVerificationRequest
import com.example.medicaremobile.model.PatientVerificationResendRequest
import com.example.medicaremobile.model.PatientVerificationResponse
import com.example.medicaremobile.model.RendezVousMobile
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    @POST("api/utilisateurs/patients")
    suspend fun inscrirePatient(
        @Body request: PatientRegistrationRequest
    ): Response<ResponseBody>

    @POST("api/auth/patients/email-verification/verify")
    suspend fun verifierEmailPatient(
        @Body request: PatientVerificationRequest
    ): Response<PatientVerificationResponse>

    @POST("api/auth/patients/email-verification/resend")
    suspend fun renvoyerVerificationPatient(
        @Body request: PatientVerificationResendRequest
    ): Response<PatientVerificationResponse>

    @GET("api/mobile/medecins")
    suspend fun getMedecinsActifs(
        @Query("recherche") recherche: String? = null,
        @Query("specialite") specialite: String? = null
    ): Response<List<Medecin>>

    @GET("api/mobile/medecins/{id}")
    suspend fun getMedecin(@Path("id") id: String): Response<Medecin>

    @GET("api/mobile/medecins/{id}/disponibilites")
    suspend fun getDisponibilites(
        @Path("id") id: String,
        @Query("debut") debut: String,
        @Query("fin") fin: String
    ): Response<List<DisponibiliteJour>>

    @POST("api/mobile/rendez-vous")
    suspend fun creerRendezVous(
        @Body request: CreerRendezVousRequest
    ): Response<RendezVousMobile>

    @GET("api/mobile/rendez-vous/mes-rendez-vous")
    suspend fun getMesRendezVous(): Response<List<RendezVousMobile>>

    @GET("api/mobile/rendez-vous/{id}")
    suspend fun getRendezVous(@Path("id") id: String): Response<RendezVousMobile>

    @GET("api/mobile/rendez-vous/{id}/ordonnance")
    suspend fun getOrdonnance(@Path("id") id: String): Response<OrdonnanceMobile>

    @PATCH("api/mobile/rendez-vous/{id}/annuler")
    suspend fun annulerRendezVous(@Path("id") id: String): Response<RendezVousMobile>

    @GET("api/mobile/patient/profil")
    suspend fun getProfil(): Response<PatientProfil>

    @GET("api/mobile/notifications")
    suspend fun getNotifications(): Response<List<NotificationMobile>>

    @GET("api/mobile/notifications/non-lues/count")
    suspend fun getNombreNotificationsNonLues(): Response<NotificationUnreadCount>

    @PATCH("api/mobile/notifications/{id}/lire")
    suspend fun marquerNotificationLue(@Path("id") id: String): Response<NotificationMobile>

    @POST("api/mobile/assistant-medical/chat")
    suspend fun discuterAvecAssistant(
        @Body request: MedicalChatRequest
    ): Response<MedicalChatResponse>
}