package com.example.medicaremobile.repository

import com.example.medicaremobile.model.Medecin
import com.example.medicaremobile.network.RetrofitInstance
import com.example.medicaremobile.utils.SessionManager
import retrofit2.Response

class MedecinRepository(
    private val sessionManager: SessionManager
) {

    fun getAuthToken(): String? = sessionManager.fetchAuthToken()

    fun getConnectedUserName(): String = sessionManager.getConnectedUserName()

    fun isAdmin(): Boolean = sessionManager.isAdmin()

    fun logout() = sessionManager.logout()

    private fun bearerToken(): String? {
        val raw = sessionManager.fetchAuthToken()?.trim() ?: return null
        if (raw.isBlank()) return null
        return if (raw.startsWith("Bearer ", ignoreCase = true)) raw else "Bearer $raw"
    }

    suspend fun getMedecins(): Response<List<Medecin>> {
        val authToken = bearerToken() ?: throw IllegalStateException("Token manquant")
        RetrofitInstance.authToken = authToken.removePrefix("Bearer ").trim()
        return RetrofitInstance.api.getMedecinsActifs()
    }

}