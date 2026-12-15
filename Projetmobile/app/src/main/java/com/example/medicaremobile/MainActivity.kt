package com.example.medicaremobile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.browser.customtabs.CustomTabsIntent
import com.example.medicaremobile.utils.SessionManager
import com.example.medicaremobile.network.RetrofitInstance
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.AppAuthConfiguration
import net.openid.appauth.ResponseTypeValues
import net.openid.appauth.CodeVerifierUtil
import net.openid.appauth.connectivity.ConnectionBuilder
import java.net.HttpURLConnection
import java.net.URL

class UnsafeConnectionBuilder : ConnectionBuilder {
    companion object {
        val INSTANCE = UnsafeConnectionBuilder()
    }

    override fun openConnection(uri: Uri): HttpURLConnection {
        val url = URL(uri.toString())
        return url.openConnection() as HttpURLConnection
    }
}

class MainActivity : AppCompatActivity() {

    private lateinit var authService: AuthorizationService
    private lateinit var sessionManager: SessionManager
    private val TAG = "KeycloakDebug"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        sessionManager = SessionManager(this)

        // Vérification de session
        val existingToken = sessionManager.fetchAuthToken()
        if (!existingToken.isNullOrBlank() && sessionManager.hasValidPatientSession()) {
            RetrofitInstance.authToken = existingToken
            val intent = Intent(this, HomeActivity::class.java).apply {
                putExtra("ACCESS_TOKEN", existingToken)
            }
            startActivity(intent)
            finish()
            return
        }
        if (!existingToken.isNullOrBlank()) {
            sessionManager.logout()
            RetrofitInstance.authToken = null
            Toast.makeText(
                this,
                "Votre session a expiré. Veuillez vous reconnecter.",
                Toast.LENGTH_LONG
            ).show()
        }

        val appAuthConfig = AppAuthConfiguration.Builder()
            .setConnectionBuilder(UnsafeConnectionBuilder.INSTANCE)
            .build()

        authService = AuthorizationService(this, appAuthConfig)

        val btnLogin = findViewById<Button>(R.id.btnLoginKeycloak)
        btnLogin.setOnClickListener {
            startKeycloakLogin()
        }
        findViewById<Button>(R.id.btnOpenPatientRegistration).setOnClickListener {
            startActivity(Intent(this, PatientRegistrationActivity::class.java))
        }
    }

    private fun startKeycloakLogin() {
        val authEndpoint = Uri.parse("http://192.168.1.151:8011/realms/medical-system/protocol/openid-connect/auth")
        val tokenEndpoint = Uri.parse("http://192.168.1.151:8011/realms/medical-system/protocol/openid-connect/token")

        val serviceConfig = AuthorizationServiceConfiguration(authEndpoint, tokenEndpoint)
        val clientId = "medicare-mobile-client"
        val redirectUri = Uri.parse("com.example.medicaremobile://oauth2redirect")

        val codeVerifier = CodeVerifierUtil.generateRandomCodeVerifier()
        val codeChallenge = CodeVerifierUtil.deriveCodeVerifierChallenge(codeVerifier)
        val request = AuthorizationRequest.Builder(
            serviceConfig,
            clientId,
            ResponseTypeValues.CODE,
            redirectUri
        )
            .setScope("openid profile email")
            .setPrompt("login")
            .setCodeVerifier(codeVerifier, codeChallenge, "S256")
            .build()

        val customTabsIntent = CustomTabsIntent.Builder().build()
        val authIntent = authService.getAuthorizationRequestIntent(request, customTabsIntent)

        try {
            startActivityForResult(authIntent, 100)
            Log.d(TAG, "Intent lancé avec succès vers le navigateur.")
        } catch (e: Exception) {
            Log.e(TAG, "Erreur lors du lancement de l'intent: ${e.message}")
            Toast.makeText(this, "Erreur ouverture navigateur : ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 100 && data != null) {
            val resp = AuthorizationResponse.fromIntent(data)
            val ex = AuthorizationException.fromIntent(data)

            if (resp != null) {
                authService.performTokenRequest(resp.createTokenExchangeRequest()) { response, exception ->
                    if (response != null) {
                        val accessToken = response.accessToken
                        runOnUiThread {
                            Toast.makeText(this, "Connexion réussie !", Toast.LENGTH_SHORT).show()
                        }
                        if (accessToken != null) {
                            // 💾 SAUVEGARDE DU TOKEN DANS LE SESSION MANAGER (SharedPreferences)
                            sessionManager.saveAuthToken(accessToken)
                            sessionManager.saveRefreshToken(response.refreshToken)
                            RetrofitInstance.authToken = accessToken

                            if (!sessionManager.isPatient()) {
                                runOnUiThread {
                                    Toast.makeText(
                                        this,
                                        "Cette application est réservée aux patients.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                sessionManager.logout()
                                RetrofitInstance.authToken = null
                                return@performTokenRequest
                            }

                            // 🚀 Redirection lel HomeActivity w passage taâ el Token
                            val intent = Intent(this, HomeActivity::class.java).apply {
                                putExtra("ACCESS_TOKEN", accessToken)
                            }
                            startActivity(intent)
                            finish()
                        }
                    } else {
                        runOnUiThread {
                            Toast.makeText(this, "Erreur token : ${exception?.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            } else if (ex != null) {
                Log.e(TAG, "Erreur Auth: ${ex.message}")
            }
        }
    }
}