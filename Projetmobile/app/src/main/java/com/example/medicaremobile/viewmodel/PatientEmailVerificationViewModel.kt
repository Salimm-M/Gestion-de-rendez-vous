package com.example.medicaremobile.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.medicaremobile.repository.PatientRegistrationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

class PatientEmailVerificationViewModel(
    private val repository: PatientRegistrationRepository
) : ViewModel() {
    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _message = MutableLiveData<String?>()
    val message: LiveData<String?> = _message

    private val _verified = MutableLiveData(false)
    val verified: LiveData<Boolean> = _verified

    fun verifier(token: String?) {
        if (token.isNullOrBlank()) {
            _message.value = "Le lien de vérification est incomplet ou invalide."
            return
        }
        envoyerRequete(estVerification = true) {
            repository.verifierEmail(token)
        }
    }

    fun renvoyer(email: String) {
        val normalized = email.trim().lowercase()
        if (!normalized.matches(Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))) {
            _message.value = "Saisissez une adresse e-mail valide pour demander un nouveau lien."
            return
        }
        envoyerRequete(estVerification = false) {
            repository.renvoyerVerification(normalized)
        }
    }

    private fun envoyerRequete(
        estVerification: Boolean,
        requete: suspend () -> retrofit2.Response<com.example.medicaremobile.model.PatientVerificationResponse>
    ) {
        if (_loading.value == true) return
        _loading.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = requete()
                if (response.isSuccessful) {
                    val texte = response.body()?.message ?: "Opération terminée."
                    _message.postValue(texte)
                    _verified.postValue(estVerification)
                } else {
                    val error = response.errorBody()?.string()
                    val texte = error?.let {
                        runCatching { JSONObject(it).optString("message") }.getOrNull()
                    }.orEmpty()
                    _message.postValue(
                        texte.ifBlank {
                            "La vérification a échoué (${response.code()}). " +
                                "Vérifiez le lien ou demandez-en un nouveau."
                        }
                    )
                }
            } catch (_: Exception) {
                _message.postValue(
                    "Impossible de joindre le serveur. Vérifiez votre connexion puis réessayez."
                )
            } finally {
                _loading.postValue(false)
            }
        }
    }
}

class PatientEmailVerificationViewModelFactory(
    private val repository: PatientRegistrationRepository = PatientRegistrationRepository()
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PatientEmailVerificationViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PatientEmailVerificationViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel inconnu")
    }
}
