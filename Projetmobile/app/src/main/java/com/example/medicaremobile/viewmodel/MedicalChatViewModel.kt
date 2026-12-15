package com.example.medicaremobile.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.medicaremobile.model.MedicalChatMessage
import com.example.medicaremobile.model.MedicalChatRequest
import com.example.medicaremobile.model.MedicalChatTurn
import com.example.medicaremobile.repository.MedicalChatRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MedicalChatViewModel(
    private val repository: MedicalChatRepository
) : ViewModel() {
    private val history = mutableListOf<MedicalChatTurn>()
    private val _messages = MutableLiveData<List<MedicalChatMessage>>(
        listOf(
            MedicalChatMessage(
                role = "ASSISTANT",
                text = "Bonjour. Je peux vous aider à réfléchir à vos symptômes et vous orienter. " +
                    "Je ne pose pas de diagnostic. Quels symptômes ressentez-vous ?"
            )
        )
    )
    val messages: LiveData<List<MedicalChatMessage>> = _messages

    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading

    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    fun envoyer(message: String) {
        val texte = message.trim()
        if (texte.isBlank() || _loading.value == true) return

        _error.value = null
        _messages.value = _messages.value.orEmpty() +
            MedicalChatMessage(role = "USER", text = texte)
        _loading.value = true

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val request = MedicalChatRequest(
                    message = texte,
                    history = history.takeLast(12)
                )
                val response = repository.discuter(request)
                if (!response.isSuccessful) {
                    _error.postValue(
                        if (response.code() == 401 || response.code() == 403) {
                            "Votre session a expiré. Reconnectez-vous puis réessayez."
                        } else {
                            "L’assistant n’a pas pu répondre (${response.code()}). Réessayez."
                        }
                    )
                    return@launch
                }

                val answer = response.body()
                if (answer == null) {
                    _error.postValue("L’assistant a retourné une réponse vide. Réessayez.")
                    return@launch
                }

                history.add(MedicalChatTurn("USER", texte))
                history.add(
                    MedicalChatTurn(
                        "ASSISTANT",
                        buildString {
                            append(answer.message)
                            if (answer.pistesPossibles.isNotEmpty()) {
                                append("\nPistes évoquées : ")
                                append(answer.pistesPossibles.joinToString(", "))
                            }
                            answer.specialite?.let {
                                append("\nSpécialité suggérée : ")
                                append(it)
                            }
                            if (answer.questionSuivante.isNotBlank()) {
                                append("\nQuestion de suivi : ")
                                append(answer.questionSuivante)
                            }
                        }.take(2000)
                    )
                )
                if (history.size > 12) {
                    history.subList(0, history.size - 12).clear()
                }
                _messages.postValue(
                    _messages.value.orEmpty() +
                        MedicalChatMessage("ASSISTANT", answer.message, answer)
                )
            } catch (_: Exception) {
                _error.postValue(
                    "Impossible de joindre l’assistant. Vérifiez votre connexion puis réessayez."
                )
            } finally {
                _loading.postValue(false)
            }
        }
    }

    fun nouvelleConsultation() {
        history.clear()
        _error.value = null
        _messages.value = listOf(
            MedicalChatMessage(
                role = "ASSISTANT",
                text = "Nouvelle consultation. Quels symptômes ressentez-vous ?"
            )
        )
    }
}

class MedicalChatViewModelFactory(
    private val repository: MedicalChatRepository = MedicalChatRepository()
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MedicalChatViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MedicalChatViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel inconnu")
    }
}
