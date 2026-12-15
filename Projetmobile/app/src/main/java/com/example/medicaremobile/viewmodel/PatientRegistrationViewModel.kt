package com.example.medicaremobile.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.medicaremobile.model.PatientRegistrationRequest
import com.example.medicaremobile.repository.PatientRegistrationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

class PatientRegistrationViewModel(
    private val repository: PatientRegistrationRepository
) : ViewModel() {
    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    private val _registered = MutableLiveData(false)
    val registered: LiveData<Boolean> = _registered
    private val _registeredEmail = MutableLiveData<String?>()
    val registeredEmail: LiveData<String?> = _registeredEmail
    private val _resendMessage = MutableLiveData<String?>()
    val resendMessage: LiveData<String?> = _resendMessage

    fun inscrire(
        nom: String,
        prenom: String,
        email: String,
        telephone: String,
        motDePasse: String
    ) {
        if (_loading.value == true) return

        val nomNettoye = nom.trim()
        val prenomNettoye = prenom.trim()
        val emailNettoye = email.trim().lowercase()
        val telephoneNettoye = telephone.trim()
        val validation = valider(nomNettoye, prenomNettoye, emailNettoye, telephoneNettoye, motDePasse)
        if (validation != null) {
            _error.value = validation
            return
        }

        _error.value = null
        _loading.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = repository.inscrire(
                    PatientRegistrationRequest(
                        nom = nomNettoye,
                        prenom = prenomNettoye,
                        email = emailNettoye,
                        telephone = telephoneNettoye,
                        motDePasse = motDePasse
                    )
                )
                if (response.isSuccessful) {
                    _registeredEmail.postValue(emailNettoye)
                    _registered.postValue(true)
                } else {
                    val body = response.errorBody()?.string()
                    val message = body?.let {
                        runCatching { JSONObject(it).optString("message") }.getOrNull()
                    }.orEmpty()
                    _error.postValue(
                        message.ifBlank { "Inscription impossible (${response.code()})." }
                    )
                }
            } catch (_: Exception) {
                _error.postValue(
                    "Impossible de joindre le serveur. Vérifiez votre connexion puis réessayez."
                )
            } finally {
                _loading.postValue(false)
            }
        }
    }

    fun renvoyerVerification() {
        val email = _registeredEmail.value ?: return
        if (_loading.value == true) return

        _error.value = null
        _resendMessage.value = null
        _loading.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = repository.renvoyerVerification(email)
                if (response.isSuccessful) {
                    _resendMessage.postValue(
                        response.body()?.message
                            ?: "Si le compte est en attente, un nouvel email sera envoyé."
                    )
                } else {
                    _error.postValue(
                        response.errorBody()?.string()?.let(::messageErreur)
                            ?: "Impossible de renvoyer l’email (${response.code()})."
                    )
                }
            } catch (_: Exception) {
                _error.postValue(
                    "Impossible de joindre le serveur. Réessayez plus tard."
                )
            } finally {
                _loading.postValue(false)
            }
        }
    }

    private fun valider(
        nom: String,
        prenom: String,
        email: String,
        telephone: String,
        motDePasse: String
    ): String? {
        if (nom.isBlank() || prenom.isBlank() || email.isBlank()
            || telephone.isBlank() || motDePasse.isBlank()
        ) return "Tous les champs sont obligatoires."
        if (nom.length > 100 || prenom.length > 100) {
            return "Le nom et le prénom ne peuvent pas dépasser 100 caractères."
        }
        if (!email.matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))) {
            return "Saisissez une adresse e-mail valide."
        }
        if (email.length > 254) return "L’adresse e-mail est trop longue."
        if (!telephone.matches(Regex("^(\\+216)?\\s?[0-9]{2}\\s?[0-9]{3}\\s?[0-9]{3}$"))) {
            return "Saisissez un numéro de téléphone valide."
        }
        if (motDePasse.length < 8 || motDePasse.length > 128) {
            return "Le mot de passe doit contenir entre 8 et 128 caractères."
        }
        return null
    }

    private fun messageErreur(body: String): String? =
        runCatching { JSONObject(body).optString("message").takeIf { it.isNotBlank() } }
            .getOrNull()
}

class PatientRegistrationViewModelFactory(
    private val repository: PatientRegistrationRepository = PatientRegistrationRepository()
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PatientRegistrationViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PatientRegistrationViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel inconnu")
    }
}