package com.example.medicaremobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.medicaremobile.repository.RendezVousRepository

class RendezVousViewModelFactory(
    private val repository: RendezVousRepository = RendezVousRepository()
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RendezVousViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return RendezVousViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel inconnu")
    }
}
