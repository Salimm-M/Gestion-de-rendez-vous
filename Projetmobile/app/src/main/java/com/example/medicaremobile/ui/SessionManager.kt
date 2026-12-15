package com.example.medicaremobile.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

class SessionManager(context: Context) {
    private var prefs: SharedPreferences =
        context.getSharedPreferences("MedicarePrefs", Context.MODE_PRIVATE)

    companion object {
        private const val USER_TOKEN = "user_token"
        private const val REFRESH_TOKEN = "refresh_token"
        private const val EXPECTED_ISSUER =
            "http://192.168.1.151:8011/realms/medical-system"
    }

    fun saveAuthToken(token: String) {
        prefs.edit().putString(USER_TOKEN, token).apply()
        com.example.medicaremobile.network.RetrofitInstance.authToken = token
    }

    fun saveRefreshToken(token: String?) {
        prefs.edit().putString(REFRESH_TOKEN, token).apply()
    }

    fun fetchRefreshToken(): String? = prefs.getString(REFRESH_TOKEN, null)

    fun fetchAuthToken(): String? {
        return prefs.getString(USER_TOKEN, null)
    }

    fun hasValidPatientSession(): Boolean {
        val payload = decodeJwtPayload() ?: return false
        val issuer = payload.optString("iss")
        val expiry = payload.optLong("exp", 0)
        return issuer == EXPECTED_ISSUER
                && expiry > Instant.now().epochSecond
                && isPatient()
    }

    fun getConnectedUserName(): String {
        val payload = decodeJwtPayload() ?: return "Utilisateur"
        return payload.optString("name").takeIf { it.isNotBlank() }
            ?: payload.optString("preferred_username").takeIf { it.isNotBlank() }
            ?: payload.optString("email").takeIf { it.isNotBlank() }
            ?: "Utilisateur"
    }

    fun isAdmin(): Boolean {
        val payload = decodeJwtPayload() ?: return false
        val roles = mutableSetOf<String>()

        // 1) realm_access.roles (K%%%eycloak standard)
        payload.optJSONObject("realm_access")?.optJSONArray("roles")?.let { arr ->
            extractStrings(arr, roles)
        }

        // 2) resource_access.<client>.roles
        payload.optJSONObject("resource_access")?.let { resAccess ->
            val keys = resAccess.keys()
            while (keys.hasNext()) {
                val clientObj = resAccess.optJSONObject(keys.next())
                clientObj?.optJSONArray("roles")?.let { arr ->
                    extractStrings(arr, roles)
                }
            }
        }

        // 3) role / roles direct fi payload ken mawjoud
        payload.optString("role").takeIf { it.isNotBlank() }?.let { roles.add(it.uppercase()) }
        payload.optJSONArray("roles")?.let { extractStrings(it, roles) }

        return roles.any { it.contains("ADMIN", ignoreCase = true) }
    }

    fun isPatient(): Boolean {
        val payload = decodeJwtPayload() ?: return false
        val roles = mutableSetOf<String>()
        payload.optJSONObject("realm_access")?.optJSONArray("roles")?.let { arr ->
            extractStrings(arr, roles)
        }
        payload.optJSONObject("resource_access")?.let { resources ->
            val keys = resources.keys()
            while (keys.hasNext()) {
                resources.optJSONObject(keys.next())
                    ?.optJSONArray("roles")
                    ?.let { extractStrings(it, roles) }
            }
        }
        return roles.any { it.equals("PATIENT", ignoreCase = true) }
    }

    private fun extractStrings(array: JSONArray, target: MutableSet<String>) {
        for (i in 0 until array.length()) {
            val item = array.optString(i)
            if (item.isNotBlank()) {
                target.add(item.uppercase())
            }
        }
    }

    private fun decodeJwtPayload(): JSONObject? {
        val rawToken = fetchAuthToken()?.removePrefix("Bearer ")?.trim() ?: return null
        return try {
            val parts = rawToken.split(".")
            if (parts.size < 2) return null
            val decodedBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP)
            JSONObject(String(decodedBytes, Charsets.UTF_8))
        } catch (_: Exception) {
            null
        }
    }

    fun logout() {
        prefs.edit().clear().apply()
        com.example.medicaremobile.network.RetrofitInstance.authToken = null
    }
}