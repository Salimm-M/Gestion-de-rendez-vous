package com.example.medicaremobile.viewmodel

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.medicaremobile.model.Medecin
import com.example.medicaremobile.repository.MedecinRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MedecinViewModel(
    private val repository: MedecinRepository
) : ViewModel() {

    private var allMedecins: List<Medecin> = emptyList()
    private var currentQuery: String = ""
    private var currentSpecialite: String = "Toutes"

    private val _medecins = MutableLiveData<List<Medecin>>(emptyList())
    val medecins: LiveData<List<Medecin>> = _medecins

    private val _specialites = MutableLiveData<List<String>>(listOf("Toutes"))
    val specialites: LiveData<List<String>> = _specialites

    private val _selectedMedecin = MutableLiveData<Medecin?>()
    val selectedMedecin: LiveData<Medecin?> = _selectedMedecin

    private val _isAdmin = MutableLiveData<Boolean>(false)
    val isAdmin: LiveData<Boolean> = _isAdmin

    private val _actionMessage = MutableLiveData<String?>()
    val actionMessage: LiveData<String?> = _actionMessage

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val _connectedUserName = MutableLiveData<String>()
    val connectedUserName: LiveData<String> = _connectedUserName

    fun hasValidToken(): Boolean {
        return !repository.getAuthToken().isNullOrBlank()
    }

    fun loadSessionInfo() {
        _connectedUserName.value = repository.getConnectedUserName()
        _isAdmin.value = repository.isAdmin()
    }

    fun logout() {
        repository.logout()
    }

    fun selectMedecin(medecin: Medecin) {
        _selectedMedecin.value = medecin
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun fetchMedecins() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = repository.getMedecins()
                Log.d("MEDECIN_DEBUG", "HTTP Status Code: ${response.code()}")

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    allMedecins = body

                    val distinctSpecialites = buildList {
                        add("Toutes")
                        body.mapNotNull { it.specialite?.trim() }
                            .filter { it.isNotBlank() }
                            .distinct()
                            .sorted()
                            .forEach { add(it) }
                    }

                    _specialites.postValue(distinctSpecialites)
                    _errorMessage.postValue(null)
                    applyFilters()
                } else {
                    val errBody = response.errorBody()?.string()
                    Log.e("MEDECIN_DEBUG", "Erreur serveur: ${response.code()} - $errBody")
                    _errorMessage.postValue("Erreur serveur: ${response.code()}")
                }
            } catch (e: Exception) {
                Log.e("MEDECIN_DEBUG", "Erreur réseau: ${e.message}", e)
                _errorMessage.postValue("Erreur réseau: ${e.message}")
            }
        }
    }


    fun updateSearchQuery(query: String) {
        currentQuery = query.trim()
        applyFilters()
    }

    fun selectSpecialite(specialite: String) {
        currentSpecialite = specialite.ifBlank { "Toutes" }
        applyFilters()
    }

    private fun applyFilters() {
        val filtered = allMedecins.filter { medecin ->
            val matchesSpecialite = currentSpecialite == "Toutes" ||
                    medecin.specialite.equals(currentSpecialite, ignoreCase = true)

            val fullName = "${medecin.nom.orEmpty()} ${medecin.prenom.orEmpty()}".trim()
            val spec = medecin.specialite.orEmpty()

            val matchesQuery = currentQuery.isEmpty() ||
                    fullName.contains(currentQuery, ignoreCase = true) ||
                    spec.contains(currentQuery, ignoreCase = true)

            matchesSpecialite && matchesQuery
        }
        _medecins.postValue(filtered)
    }
}