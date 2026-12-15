package com.example.medicaremobile.viewmodel

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.medicaremobile.model.CreerRendezVousRequest
import com.example.medicaremobile.model.DisponibiliteJour
import com.example.medicaremobile.model.Medecin
import com.example.medicaremobile.model.NotificationMobile
import com.example.medicaremobile.model.PatientProfil
import com.example.medicaremobile.model.OrdonnanceMobile
import com.example.medicaremobile.model.OrdonnancePatientMobile
import com.example.medicaremobile.model.RendezVousMobile
import com.example.medicaremobile.repository.RendezVousRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RendezVousViewModel(
    private val repository: RendezVousRepository
) : ViewModel() {
    private val _medecins = MutableLiveData<List<Medecin>>(emptyList())
    val medecins: LiveData<List<Medecin>> = _medecins
    private val _selectedMedecin = MutableLiveData<Medecin?>()
    val selectedMedecin: LiveData<Medecin?> = _selectedMedecin
    private val _disponibilites = MutableLiveData<List<DisponibiliteJour>>(emptyList())
    val disponibilites: LiveData<List<DisponibiliteJour>> = _disponibilites
    private val _mesRendezVous = MutableLiveData<List<RendezVousMobile>>(emptyList())
    val mesRendezVous: LiveData<List<RendezVousMobile>> = _mesRendezVous
    private val _selectedRendezVous = MutableLiveData<RendezVousMobile?>()
    val selectedRendezVous: LiveData<RendezVousMobile?> = _selectedRendezVous
    private val _ordonnance = MutableLiveData<OrdonnanceMobile?>()
    val ordonnance: LiveData<OrdonnanceMobile?> = _ordonnance
    private val _mesOrdonnances = MutableLiveData<List<OrdonnancePatientMobile>>(emptyList())
    val mesOrdonnances: LiveData<List<OrdonnancePatientMobile>> = _mesOrdonnances
    private val _notifications = MutableLiveData<List<NotificationMobile>>(emptyList())
    val notifications: LiveData<List<NotificationMobile>> = _notifications
    private val _notificationsNonLues = MutableLiveData(0)
    val notificationsNonLues: LiveData<Int> = _notificationsNonLues
    private val _notificationLoading = MutableLiveData(false)
    val notificationLoading: LiveData<Boolean> = _notificationLoading
    private val _notificationError = MutableLiveData<String?>()
    val notificationError: LiveData<String?> = _notificationError
    private val _profil = MutableLiveData<PatientProfil?>()
    val profil: LiveData<PatientProfil?> = _profil
    private val _loading = MutableLiveData(false)
    val loading: LiveData<Boolean> = _loading
    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error
    private val _success = MutableLiveData<String?>()
    val success: LiveData<String?> = _success

    fun selectMedecin(medecin: Medecin) {
        _selectedMedecin.value = medecin
    }

    fun clearMessages() {
        _error.value = null
        _success.value = null
    }

    fun chargerNotifications() {
        viewModelScope.launch(Dispatchers.IO) {
            _notificationLoading.postValue(true)
            _notificationError.postValue(null)
            try {
                val response = repository.getNotifications()
                if (response.isSuccessful) {
                    val liste = response.body().orEmpty()
                    _notifications.postValue(liste)
                    _notificationsNonLues.postValue(liste.count { !it.lue })
                } else {
                    _notificationError.postValue(
                        "Impossible de charger les notifications (${response.code()})"
                    )
                }
            } catch (error: Exception) {
                _notificationError.postValue(error.message ?: "Erreur réseau")
            } finally {
                _notificationLoading.postValue(false)
            }
        }
    }

    fun chargerCompteurNotifications() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = repository.getNombreNotificationsNonLues()
                if (response.isSuccessful) {
                    _notificationsNonLues.postValue(response.body()?.nonLues ?: 0)
                } else {
                    _notificationError.postValue(
                        "Impossible de charger le compteur (${response.code()})"
                    )
                }
            } catch (error: Exception) {
                _notificationError.postValue(error.message ?: "Erreur réseau")
            }
        }
    }

    fun marquerNotificationLue(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _notificationError.postValue(null)
            try {
                val response = repository.marquerNotificationLue(id)
                if (response.isSuccessful) {
                    val notificationLue = response.body()
                    if (notificationLue != null) {
                        val notificationsActuelles = _notifications.value.orEmpty()
                        val etaitNonLue = notificationsActuelles
                            .firstOrNull { it.id == id }?.lue == false
                        _notifications.postValue(
                            notificationsActuelles.map {
                                if (it.id == id) notificationLue else it
                            }
                        )
                        if (etaitNonLue) {
                            _notificationsNonLues.postValue(
                                (_notificationsNonLues.value ?: 0).coerceAtLeast(1) - 1
                            )
                        }
                    }
                } else {
                    _notificationError.postValue(
                        "Impossible de marquer la notification comme lue (${response.code()})"
                    )
                }
            } catch (error: Exception) {
                _notificationError.postValue(error.message ?: "Erreur réseau")
            }
        }
    }

    fun chargerMedecins(recherche: String? = null, specialite: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            _loading.postValue(true)
            try {
                val response = repository.getMedecins(recherche, specialite)
                if (response.isSuccessful) {
                    _medecins.postValue(response.body().orEmpty())
                    _error.postValue(null)
                } else {
                    _error.postValue("Erreur médecins (${response.code()})")
                }
            } catch (error: Exception) {
                _error.postValue(error.message ?: "Erreur réseau")
            } finally {
                _loading.postValue(false)
            }
        }
    }

    fun chargerMedecin(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = repository.getMedecin(id)
                if (response.isSuccessful) {
                    _selectedMedecin.postValue(response.body())
                } else {
                    _error.postValue("Impossible de charger le médecin (${response.code()})")
                }
            } catch (error: Exception) {
                _error.postValue(error.message ?: "Erreur réseau")
            }
        }
    }

    fun chargerDisponibilites(id: String, debut: String, fin: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _loading.postValue(true)
            try {
                val response = repository.getDisponibilites(id, debut, fin)
                if (response.isSuccessful) {
                    _disponibilites.postValue(response.body().orEmpty())
                    _error.postValue(null)
                } else {
                    _error.postValue("Disponibilités indisponibles (${response.code()})")
                }
            } catch (error: Exception) {
                _error.postValue(error.message ?: "Erreur réseau")
            } finally {
                _loading.postValue(false)
            }
        }
    }

    fun creerRendezVous(request: CreerRendezVousRequest) {
        viewModelScope.launch(Dispatchers.IO) {
            _loading.postValue(true)
            try {
                val response = repository.creer(request)
                if (response.isSuccessful) {
                    _success.postValue("Rendez-vous enregistré.")
                    chargerMesRendezVous()
                } else {
                    _error.postValue(lireMessage(response.errorBody()?.string(), response.code()))
                }
            } catch (error: Exception) {
                _error.postValue(error.message ?: "Erreur réseau")
            } finally {
                _loading.postValue(false)
            }
        }
    }

    fun chargerMesRendezVous() {
        viewModelScope.launch(Dispatchers.IO) {
            _loading.postValue(true)
            try {
                val response = repository.getMesRendezVous()
                if (response.isSuccessful) {
                    _mesRendezVous.postValue(response.body().orEmpty())
                    _error.postValue(null)
                } else {
                    _error.postValue("Impossible de charger vos rendez-vous (${response.code()})")
                }
            } catch (error: Exception) {
                _error.postValue(error.message ?: "Erreur réseau")
            } finally {
                _loading.postValue(false)
            }
        }
    }

    fun chargerDetailRendezVous(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = repository.getRendezVous(id)
                if (response.isSuccessful) {
                    _selectedRendezVous.postValue(response.body())
                    _error.postValue(null)
                } else {
                    _error.postValue("Impossible de charger le rendez-vous (${response.code()})")
                }
            } catch (error: Exception) {
                _error.postValue(error.message ?: "Erreur réseau")
            }
        }
    }

    fun chargerOrdonnance(rendezVousId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _ordonnance.postValue(null)
            try {
                val response = repository.getOrdonnance(rendezVousId)
                if (response.isSuccessful) {
                    _ordonnance.postValue(response.body())
                } else {
                    _error.postValue("Impossible de charger l’ordonnance (${response.code()})")
                }
            } catch (error: Exception) {
                _error.postValue(error.message ?: "Erreur réseau")
            }
        }
    }

    fun chargerMesOrdonnances() {
        viewModelScope.launch(Dispatchers.IO) {
            _loading.postValue(true)
            _error.postValue(null)
            try {
                val rendezVousResponse = repository.getMesRendezVous()
                if (!rendezVousResponse.isSuccessful) {
                    _error.postValue("Impossible de charger vos rendez-vous (${rendezVousResponse.code()})")
                    return@launch
                }

                val ordonnances = mutableListOf<OrdonnancePatientMobile>()
                rendezVousResponse.body().orEmpty()
                    .filter { it.statut == "TERMINE" }
                    .forEach { rendezVous ->
                        val response = repository.getOrdonnance(rendezVous.id)
                        if (response.isSuccessful) {
                            response.body()?.let { ordonnance ->
                                ordonnances.add(OrdonnancePatientMobile(rendezVous, ordonnance))
                            }
                        } else {
                            _error.postValue("Impossible de charger une ordonnance (${response.code()})")
                            return@launch
                        }
                    }

                _mesOrdonnances.postValue(ordonnances)
            } catch (error: Exception) {
                _error.postValue(error.message ?: "Erreur réseau")
            } finally {
                _loading.postValue(false)
            }
        }
    }

    fun annulerRendezVous(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = repository.annuler(id)
                if (response.isSuccessful) {
                    _success.postValue("Rendez-vous annulé.")
                    chargerMesRendezVous()
                } else {
                    _error.postValue(lireMessage(response.errorBody()?.string(), response.code()))
                }
            } catch (error: Exception) {
                _error.postValue(error.message ?: "Erreur réseau")
            }
        }
    }

    fun chargerProfil() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = repository.getProfil()
                if (response.isSuccessful) {
                    _profil.postValue(response.body())
                } else {
                    _error.postValue("Impossible de charger le profil (${response.code()})")
                }
            } catch (error: Exception) {
                _error.postValue(error.message ?: "Erreur réseau")
            }
        }
    }

    private fun lireMessage(body: String?, code: Int): String {
        if (body != null) {
            val json = org.json.JSONObject(body)
            val message = json.optString("message")
            if (message.isNotBlank()) return message
        }
        return "Action impossible ($code)"
    }
}
